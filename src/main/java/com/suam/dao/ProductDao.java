package com.suam.dao;

import com.suam.config.Database;
import com.suam.dto.MovementRow;
import com.suam.dto.ProductFilter;
import com.suam.exception.DataAccessException;
import com.suam.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * JDBC access to products. Dynamic WHERE / ORDER BY clauses are assembled only from
 * fixed SQL fragments chosen by whitelist; every user value is a bound parameter.
 */
public class ProductDao {

    private static final String SELECT = """
            SELECT p.id, p.sku, p.name, p.description, p.category_id, c.name AS category_name,
                   p.price, p.stock_quantity, p.reorder_level, p.active
            FROM products p
            JOIN categories c ON c.id = p.category_id
            """;

    private static final Map<String, String> STATUS_SQL = Map.of(
            "all", "p.active",
            "in", "p.active AND p.stock_quantity > p.reorder_level",
            "low", "p.active AND p.stock_quantity > 0 AND p.stock_quantity <= p.reorder_level",
            "out", "p.active AND p.stock_quantity = 0",
            "attention", "p.active AND p.stock_quantity <= p.reorder_level",
            "inactive", "NOT p.active");

    private static final Map<String, String> SORT_SQL = Map.of(
            "name", "lower(p.name), p.id",
            "sku", "upper(p.sku), p.id",
            "price", "p.price DESC, lower(p.name)",
            "stock", "p.stock_quantity ASC, lower(p.name)",
            "newest", "p.created_at DESC, p.id DESC");

    // ------------------------------------------------------------------ search

    private record Where(String sql, List<Object> params) {
    }

    private static Where where(ProductFilter f) {
        StringBuilder sql = new StringBuilder(" WHERE ").append(STATUS_SQL.get(f.getStatus()));
        List<Object> params = new ArrayList<>();
        if (!f.getQ().isEmpty()) {
            sql.append(" AND (lower(p.name) LIKE ? ESCAPE '\\' OR upper(p.sku) LIKE ? ESCAPE '\\')");
            String like = "%" + escapeLike(f.getQ()) + "%";
            params.add(like.toLowerCase());
            params.add(like.toUpperCase());
        }
        if (f.getCategoryId() != null) {
            sql.append(" AND p.category_id = ?");
            params.add(f.getCategoryId());
        }
        return new Where(sql.toString(), params);
    }

    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    public long count(ProductFilter f) {
        Where w = where(f);
        String sql = "SELECT COUNT(*) FROM products p" + w.sql();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, w.params());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("count products failed", e);
        }
    }

    public List<Product> search(ProductFilter f, int limit) {
        Where w = where(f);
        String sql = SELECT + w.sql() + " ORDER BY " + SORT_SQL.get(f.getSort()) + " LIMIT ? OFFSET ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            int i = bind(ps, w.params());
            ps.setInt(i++, limit);
            ps.setInt(i, f.getOffset());
            try (ResultSet rs = ps.executeQuery()) {
                List<Product> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(map(rs));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new DataAccessException("search products failed", e);
        }
    }

    /** Counts per status tab (active products + inactive), for the filter chips. */
    public Map<String, Long> statusCounts() {
        String sql = """
                SELECT COUNT(*) FILTER (WHERE active)                                              AS all_,
                       COUNT(*) FILTER (WHERE active AND stock_quantity > reorder_level)            AS in_,
                       COUNT(*) FILTER (WHERE active AND stock_quantity > 0
                                          AND stock_quantity <= reorder_level)                    AS low_,
                       COUNT(*) FILTER (WHERE active AND stock_quantity = 0)                        AS out_,
                       COUNT(*) FILTER (WHERE NOT active)                                           AS inactive_
                FROM products
                """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return Map.of("all", rs.getLong("all_"), "in", rs.getLong("in_"), "low", rs.getLong("low_"),
                    "out", rs.getLong("out_"), "attention", rs.getLong("low_") + rs.getLong("out_"),
                    "inactive", rs.getLong("inactive_"));
        } catch (SQLException e) {
            throw new DataAccessException("statusCounts failed", e);
        }
    }

    // ------------------------------------------------------------------ single product

    public Optional<Product> findById(long id) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + " WHERE p.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("findById failed", e);
        }
    }

    public Optional<Product> findBySku(String sku) {
        return Jdbc.one(SELECT + " WHERE upper(p.sku) = upper(?)", ProductDao::map, sku);
    }

    public boolean skuExists(String sku, Long excludeId) {
        String sql = "SELECT EXISTS (SELECT 1 FROM products WHERE upper(sku) = upper(?) AND id <> ?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, sku);
            ps.setLong(2, excludeId == null ? -1 : excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("skuExists failed", e);
        }
    }

    /** Inserts inside the caller's transaction. Stock is set here and must be matched by a ledger row. */
    public long insert(Connection c, Product p) throws SQLException {
        String sql = """
                INSERT INTO products (sku, name, description, category_id, price, stock_quantity, reorder_level)
                VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getSku());
            ps.setString(2, p.getName());
            setNullableText(ps, 3, p.getDescription());
            ps.setLong(4, p.getCategoryId());
            ps.setBigDecimal(5, p.getPrice());
            ps.setInt(6, p.getStockQuantity());
            ps.setInt(7, p.getReorderLevel());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    /**
     * Updates descriptive fields only. Stock is deliberately NOT editable here: it changes
     * only through sales, receipts and adjustments, which all write the ledger (FR-015/016).
     * Past sales keep their own unit_price, so changing the price never alters history (FR-010).
     */
    public void update(Connection c, Product p) throws SQLException {
        String sql = """
                UPDATE products
                SET sku = ?, name = ?, description = ?, category_id = ?, price = ?, reorder_level = ?
                WHERE id = ?
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getSku());
            ps.setString(2, p.getName());
            setNullableText(ps, 3, p.getDescription());
            ps.setLong(4, p.getCategoryId());
            ps.setBigDecimal(5, p.getPrice());
            ps.setInt(6, p.getReorderLevel());
            ps.setLong(7, p.getId());
            ps.executeUpdate();
        }
    }

    public boolean setActive(long id, boolean active) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE products SET active = ? WHERE id = ? AND active <> ?")) {
            ps.setBoolean(1, active);
            ps.setLong(2, id);
            ps.setBoolean(3, active);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("setActive failed", e);
        }
    }

    // ------------------------------------------------------------------ history

    public List<MovementRow> recentMovements(long productId, ZoneId zone, int limit) {
        String sql = """
                SELECT (t.created_at AT TIME ZONE ?) AS local_time, t.transaction_type, t.quantity_change,
                       t.previous_quantity, t.new_quantity, t.reference_type, t.reference_id,
                       u.full_name, t.notes
                FROM inventory_transactions t
                JOIN users u ON u.id = t.user_id
                WHERE t.product_id = ?
                ORDER BY t.created_at DESC, t.id DESC
                LIMIT ?
                """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, zone.getId());
            ps.setLong(2, productId);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<MovementRow> out = new ArrayList<>();
                while (rs.next()) {
                    long ref = rs.getLong("reference_id");
                    out.add(new MovementRow(
                            rs.getTimestamp("local_time").toLocalDateTime(),
                            rs.getString("transaction_type"),
                            rs.getInt("quantity_change"),
                            rs.getInt("previous_quantity"),
                            rs.getInt("new_quantity"),
                            rs.getString("reference_type"),
                            rs.wasNull() ? null : ref,
                            rs.getString("full_name"),
                            rs.getString("notes")));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new DataAccessException("recentMovements failed", e);
        }
    }

    /** Units sold and revenue from completed sales in the last 30 days. */
    public long[] unitsSoldLast30Days(long productId) {
        String sql = """
                SELECT COALESCE(SUM(si.quantity), 0), COUNT(DISTINCT s.id)
                FROM sale_items si JOIN sales s ON s.id = si.sale_id
                WHERE si.product_id = ? AND s.status = 'COMPLETED' AND s.created_at >= now() - interval '30 days'
                """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new long[]{rs.getLong(1), rs.getLong(2)};
            }
        } catch (SQLException e) {
            throw new DataAccessException("unitsSoldLast30Days failed", e);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static int bind(PreparedStatement ps, List<Object> params) throws SQLException {
        int i = 1;
        for (Object p : params) {
            if (p instanceof Long l) ps.setLong(i++, l);
            else ps.setString(i++, (String) p);
        }
        return i;
    }

    private static void setNullableText(PreparedStatement ps, int idx, String value) throws SQLException {
        if (value == null) ps.setNull(idx, Types.VARCHAR); else ps.setString(idx, value);
    }

    private static Product map(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getLong("id"));
        p.setSku(rs.getString("sku"));
        p.setName(rs.getString("name"));
        p.setDescription(rs.getString("description"));
        p.setCategoryId(rs.getLong("category_id"));
        p.setCategoryName(rs.getString("category_name"));
        p.setPrice(rs.getBigDecimal("price"));
        p.setStockQuantity(rs.getInt("stock_quantity"));
        p.setReorderLevel(rs.getInt("reorder_level"));
        p.setActive(rs.getBoolean("active"));
        return p;
    }
}
