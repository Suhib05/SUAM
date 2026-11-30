package com.suam.dao;

import com.suam.dto.ListQuery;
import com.suam.dto.SaleDetail;
import com.suam.dto.SaleLine;
import com.suam.dto.SaleRow;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Sales, sale lines and the stock locking used by checkout and cancellation. */
public class SaleDao {

    private static final String ROW = """
            SELECT s.id, (s.created_at AT TIME ZONE ?) AS local_time, s.customer_id, c.full_name AS customer_name,
                   (SELECT COALESCE(SUM(quantity), 0) FROM sale_items WHERE sale_id = s.id) AS items,
                   s.total_amount, s.payment_method, s.status, u.full_name AS processed_by
            FROM sales s
            LEFT JOIN customers c ON c.id = s.customer_id
            JOIN users u ON u.id = s.processed_by
            """;

    static <T extends SaleRow> T fill(T r, ResultSet rs) throws SQLException {
        r.setId(rs.getLong("id"));
        r.setCreatedAt(Jdbc.localTime(rs, "local_time"));
        r.setCustomerId(Jdbc.getLong(rs, "customer_id"));
        r.setCustomerName(rs.getString("customer_name"));
        r.setItemCount(rs.getLong("items"));
        r.setTotal(rs.getBigDecimal("total_amount"));
        r.setPaymentMethod(rs.getString("payment_method"));
        r.setStatus(rs.getString("status"));
        r.setProcessedBy(rs.getString("processed_by"));
        return r;
    }

    // ------------------------------------------------------------------ history

    public record Where(String sql, List<Object> params) {
    }

    /**
     * Filters for the history page. {@code q} matches a sale number ("S-10042" or "10042")
     * or a customer name. Dates are inclusive business days.
     */
    public Where where(ListQuery f, ZoneId zone) {
        StringBuilder sb = new StringBuilder(" WHERE TRUE");
        List<Object> p = new ArrayList<>();
        if ("completed".equals(f.getStatus())) sb.append(" AND s.status = 'COMPLETED'");
        if ("cancelled".equals(f.getStatus())) sb.append(" AND s.status = 'CANCELLED'");
        if (f.getFrom() != null) {
            sb.append(" AND s.created_at >= ?");
            p.add(f.getFrom().atStartOfDay(zone).toInstant());
        }
        if (f.getTo() != null) {
            sb.append(" AND s.created_at < ?");
            p.add(f.getTo().plusDays(1).atStartOfDay(zone).toInstant());
        }
        if (f.getRefId() != null) {
            sb.append(" AND s.customer_id = ?");
            p.add(f.getRefId());
        }
        if (f.getQ() != null) {
            String digits = f.getQ().replaceFirst("(?i)^s-?", "");
            if (digits.matches("\\d{1,12}")) {
                sb.append(" AND (s.id = ? OR c.full_name ILIKE ?)");
                p.add(Long.parseLong(digits));
            } else {
                sb.append(" AND c.full_name ILIKE ?");
            }
            p.add(Jdbc.like(f.getQ()));
        }
        return new Where(sb.toString(), p);
    }

    public long count(Where w) {
        return Jdbc.count("SELECT COUNT(*) FROM sales s LEFT JOIN customers c ON c.id = s.customer_id" + w.sql(),
                w.params().toArray());
    }

    /** {completed revenue, completed count} for the filtered set. */
    public Object[] summary(Where w) {
        return Jdbc.one("SELECT COALESCE(SUM(s.total_amount) FILTER (WHERE s.status = 'COMPLETED'), 0), "
                        + "COUNT(*) FILTER (WHERE s.status = 'COMPLETED') "
                        + "FROM sales s LEFT JOIN customers c ON c.id = s.customer_id" + w.sql(),
                rs -> new Object[]{rs.getBigDecimal(1), rs.getLong(2)}, w.params().toArray()).orElseThrow();
    }

    public List<SaleRow> search(Where w, ZoneId zone, int limit, int offset) {
        List<Object> params = new ArrayList<>();
        params.add(zone.getId());
        params.addAll(w.params());
        params.add(limit);
        params.add(offset);
        return Jdbc.list(ROW + w.sql() + " ORDER BY s.created_at DESC, s.id DESC LIMIT ? OFFSET ?",
                rs -> fill(new SaleRow(), rs), params.toArray());
    }

    public List<SaleRow> forCustomer(long customerId, ZoneId zone, int limit) {
        return Jdbc.list(ROW + " WHERE s.customer_id = ? ORDER BY s.created_at DESC LIMIT ?",
                rs -> fill(new SaleRow(), rs), zone.getId(), customerId, limit);
    }

    public Optional<SaleDetail> detail(long id, ZoneId zone) {
        String sql = ROW.replace("SELECT s.id,", "SELECT s.id, s.currency, s.notes, (s.cancelled_at AT TIME ZONE ?) AS cancelled_local, "
                        + "cu.full_name AS cancelled_by_name, c.email AS customer_email, c.phone AS customer_phone,")
                + " LEFT JOIN users cu ON cu.id = s.cancelled_by WHERE s.id = ?";
        Optional<SaleDetail> d = Jdbc.one(sql, rs -> {
            SaleDetail s = fill(new SaleDetail(), rs);
            s.setCurrency(rs.getString("currency"));
            s.setNotes(rs.getString("notes"));
            s.setCancelledAt(Jdbc.localTime(rs, "cancelled_local"));
            s.setCancelledBy(rs.getString("cancelled_by_name"));
            s.setCustomerEmail(rs.getString("customer_email"));
            s.setCustomerPhone(rs.getString("customer_phone"));
            return s;
        }, zone.getId(), zone.getId(), id);
        d.ifPresent(s -> s.setLines(Jdbc.list("""
                SELECT si.product_id, p.sku, p.name, c.name AS category, si.quantity, si.unit_price
                FROM sale_items si JOIN products p ON p.id = si.product_id JOIN categories c ON c.id = p.category_id
                WHERE si.sale_id = ? ORDER BY si.id
                """, rs -> new SaleLine(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
                rs.getInt(5), rs.getBigDecimal(6), -1, true), id)));
        return d;
    }

    // ------------------------------------------------------------------ cart / checkout

    /** Current product data for the cart (read-only, no locks). */
    public List<SaleLine> cartLines(Collection<Long> ids, java.util.Map<Long, Integer> qty) {
        if (ids.isEmpty()) return List.of();
        List<SaleLine> rows = Jdbc.list("""
                SELECT p.id, p.sku, p.name, c.name, p.price, p.stock_quantity, p.active
                FROM products p JOIN categories c ON c.id = p.category_id
                WHERE p.id = ANY (?::bigint[])
                """, rs -> new SaleLine(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
                qty.getOrDefault(rs.getLong(1), 0), rs.getBigDecimal(5), rs.getInt(6), rs.getBoolean(7)),
                ids.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",", "{", "}")));
        // keep the order the cashier added them
        List<SaleLine> ordered = new ArrayList<>();
        for (Long id : ids) rows.stream().filter(r -> r.getProductId() == id).findFirst().ifPresent(ordered::add);
        return ordered;
    }

    /** Product row locked for the rest of the transaction. */
    public record LockedProduct(long id, String name, BigDecimal price, int stock, boolean active) {
    }

    /** Locks products in id order (consistent ordering prevents deadlocks between two tills). */
    public List<LockedProduct> lockProducts(Connection c, Collection<Long> ids) throws SQLException {
        Array arr = c.createArrayOf("bigint", ids.toArray());
        return Jdbc.list(c, "SELECT id, name, price, stock_quantity, active FROM products "
                        + "WHERE id = ANY (?) ORDER BY id FOR UPDATE",
                rs -> new LockedProduct(rs.getLong(1), rs.getString(2), rs.getBigDecimal(3), rs.getInt(4), rs.getBoolean(5)),
                arr);
    }

    public long insertSale(Connection c, Long customerId, long userId, BigDecimal total, String currency,
                           String payment, String notes) throws SQLException {
        return Jdbc.insert(c, "INSERT INTO sales (customer_id, processed_by, total_amount, currency, payment_method, notes) "
                + "VALUES (?, ?, ?, ?, ?, ?) RETURNING id", customerId, userId, total, currency, payment, notes);
    }

    public void insertLine(Connection c, long saleId, long productId, int qty, BigDecimal price) throws SQLException {
        Jdbc.update(c, "INSERT INTO sale_items (sale_id, product_id, quantity, unit_price, line_total) VALUES (?, ?, ?, ?, ?)",
                saleId, productId, qty, price, price.multiply(BigDecimal.valueOf(qty)));
    }

    public void setStock(Connection c, long productId, int newQty) throws SQLException {
        Jdbc.update(c, "UPDATE products SET stock_quantity = ? WHERE id = ?", newQty, productId);
    }

    // ------------------------------------------------------------------ cancellation

    public Optional<String> lockSaleStatus(Connection c, long id) throws SQLException {
        return Jdbc.one(c, "SELECT status FROM sales WHERE id = ? FOR UPDATE", rs -> rs.getString(1), id);
    }

    public List<long[]> lines(Connection c, long saleId) throws SQLException {
        return Jdbc.list(c, "SELECT product_id, quantity FROM sale_items WHERE sale_id = ? ORDER BY product_id",
                rs -> new long[]{rs.getLong(1), rs.getLong(2)}, saleId);
    }

    public int lockStock(Connection c, long productId) throws SQLException {
        return Jdbc.one(c, "SELECT stock_quantity FROM products WHERE id = ? FOR UPDATE", rs -> rs.getInt(1), productId)
                .orElseThrow();
    }

    public void markCancelled(Connection c, long id, long userId, String reason) throws SQLException {
        Jdbc.update(c, "UPDATE sales SET status = 'CANCELLED', cancelled_at = now(), cancelled_by = ?, "
                + "notes = left(COALESCE(notes || ' · ', '') || 'Cancelled: ' || ?, 255) WHERE id = ?", userId, reason, id);
    }
}
