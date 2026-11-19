package com.suam.dao;

import com.suam.config.Database;
import com.suam.dto.LowStockItem;
import com.suam.dto.RecentSale;
import com.suam.exception.DataAccessException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only queries behind the dashboard. Definitions are documented in docs/METRICS.md
 * and must stay identical to the report queries.
 */
public class DashboardDao {

    /** Revenue and units for one local calendar day. */
    public record DailyTotal(BigDecimal revenue, long items) {
        public static final DailyTotal ZERO = new DailyTotal(BigDecimal.ZERO, 0);
    }

    /** Product counts by stock status (active products only). */
    public record StockCounts(long total, long inStock, long low, long out) {
    }

    /**
     * Completed-sale revenue and units per local day, for days in [from, to).
     * Cancelled sales are excluded (FR-006).
     */
    public Map<LocalDate, DailyTotal> dailyTotals(Instant from, Instant to, ZoneId zone) {
        String sql = """
                SELECT (s.created_at AT TIME ZONE ?)::date AS day,
                       SUM(s.total_amount)                 AS revenue,
                       SUM(li.units)                       AS items
                FROM sales s
                JOIN (SELECT sale_id, SUM(quantity) AS units FROM sale_items GROUP BY sale_id) li
                  ON li.sale_id = s.id
                WHERE s.status = 'COMPLETED'
                  AND s.created_at >= ? AND s.created_at < ?
                GROUP BY day
                """;
        Map<LocalDate, DailyTotal> out = new HashMap<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, zone.getId());
            ps.setTimestamp(2, Timestamp.from(from));
            ps.setTimestamp(3, Timestamp.from(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.put(rs.getObject("day", LocalDate.class),
                            new DailyTotal(rs.getBigDecimal("revenue"), rs.getLong("items")));
                }
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("dailyTotals failed", e);
        }
    }

    public StockCounts stockCounts() {
        String sql = """
                SELECT COUNT(*)                                                         AS total,
                       COUNT(*) FILTER (WHERE stock_quantity > reorder_level)            AS in_stock,
                       COUNT(*) FILTER (WHERE stock_quantity > 0
                                          AND stock_quantity <= reorder_level)          AS low,
                       COUNT(*) FILTER (WHERE stock_quantity = 0)                        AS out_of_stock
                FROM products
                WHERE active
                """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new StockCounts(rs.getLong("total"), rs.getLong("in_stock"),
                    rs.getLong("low"), rs.getLong("out_of_stock"));
        } catch (SQLException e) {
            throw new DataAccessException("stockCounts failed", e);
        }
    }

    /** Most recent sales (any status) created before {@code before}. */
    public List<RecentSale> recentSales(Instant before, ZoneId zone, int limit) {
        String sql = """
                SELECT s.id, c.full_name, s.total_amount, s.status,
                       (s.created_at AT TIME ZONE ?) AS local_time,
                       (SELECT COALESCE(SUM(quantity), 0) FROM sale_items WHERE sale_id = s.id) AS items
                FROM sales s
                LEFT JOIN customers c ON c.id = s.customer_id
                WHERE s.created_at < ?
                ORDER BY s.created_at DESC
                LIMIT ?
                """;
        List<RecentSale> out = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, zone.getId());
            ps.setTimestamp(2, Timestamp.from(before));
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new RecentSale(
                            rs.getLong("id"),
                            rs.getString("full_name"),
                            rs.getLong("items"),
                            rs.getBigDecimal("total_amount"),
                            rs.getTimestamp("local_time").toLocalDateTime(),
                            rs.getString("status")));
                }
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("recentSales failed", e);
        }
    }

    /**
     * A short fingerprint that changes whenever anything the dashboard shows changes:
     * a new or cancelled sale, any stock movement, or a product edit.
     * The live dashboard compares it to decide whether to refresh.
     */
    public String dataVersion() {
        String sql = """
                SELECT COALESCE((SELECT MAX(id) FROM sales), 0) || '.'
                    || COALESCE((SELECT MAX(id) FROM inventory_transactions), 0) || '.'
                    || COALESCE((SELECT FLOOR(EXTRACT(EPOCH FROM MAX(updated_at)))::bigint FROM products), 0) || '.'
                    || (SELECT COUNT(*) FROM sales WHERE status = 'CANCELLED')
                """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getString(1);
        } catch (SQLException e) {
            throw new DataAccessException("dataVersion failed", e);
        }
    }

    /**
     * Active products at or below their reorder level (FR-007). Products that still have
     * some stock come first (lowest first) so the card shows what to reorder before it
     * runs out; out-of-stock products follow and are also counted separately on the card.
     */
    public List<LowStockItem> lowStock(int limit) {
        String sql = """
                SELECT p.id, p.sku, p.name, c.name AS category, p.stock_quantity, p.reorder_level
                FROM products p
                JOIN categories c ON c.id = p.category_id
                WHERE p.active AND p.stock_quantity <= p.reorder_level
                ORDER BY (p.stock_quantity = 0) ASC,
                         p.stock_quantity ASC,
                         p.stock_quantity::numeric / NULLIF(p.reorder_level, 0) ASC NULLS LAST,
                         p.name
                LIMIT ?
                """;
        List<LowStockItem> out = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new LowStockItem(
                            rs.getLong("id"), rs.getString("sku"), rs.getString("name"),
                            rs.getString("category"), rs.getInt("stock_quantity"), rs.getInt("reorder_level")));
                }
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("lowStock failed", e);
        }
    }
}
