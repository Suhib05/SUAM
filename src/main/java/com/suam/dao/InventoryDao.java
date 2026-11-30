package com.suam.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes to the append-only stock ledger. Always called inside the same transaction
 * that changes products.stock_quantity, so the two can never disagree.
 */
public class InventoryDao {

    public void insertMovement(Connection c, long productId, String type, int change, int previous,
                               String referenceType, Long referenceId, long userId, String notes)
            throws SQLException {
        String sql = """
                INSERT INTO inventory_transactions
                    (product_id, transaction_type, quantity_change, previous_quantity, new_quantity,
                     reference_type, reference_id, user_id, notes)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, productId);
            ps.setString(2, type);
            ps.setInt(3, change);
            ps.setInt(4, previous);
            ps.setInt(5, previous + change);
            ps.setString(6, referenceType);
            if (referenceId == null) ps.setNull(7, Types.BIGINT); else ps.setLong(7, referenceId);
            ps.setLong(8, userId);
            ps.setString(9, notes);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------ movement history

    /** Row of the global movement history (product name included). */
    public static class Movement extends com.suam.dto.MovementRow {
        private final long productId;
        private final String productName;
        private final String sku;

        public Movement(long productId, String productName, String sku, java.time.LocalDateTime at, String type,
                        int change, int previous, int next, String refType, Long refId, String user, String notes) {
            super(at, type, change, previous, next, refType, refId, user, notes);
            this.productId = productId;
            this.productName = productName;
            this.sku = sku;
        }

        public long getProductId() { return productId; }
        public String getProductName() { return productName; }
        public String getSku() { return sku; }
    }

    public record Where(String sql, List<Object> params) {
    }

    /** type: all | STOCK_IN | SALE | ADJUSTMENT | SALE_REVERSAL (validated by the service). */
    public Where where(String type, Long productId, java.time.LocalDate from, java.time.LocalDate to, ZoneId zone) {
        StringBuilder sb = new StringBuilder(" WHERE TRUE");
        List<Object> p = new ArrayList<>();
        if (type != null && !"all".equals(type)) {
            sb.append(" AND t.transaction_type = ?");
            p.add(type);
        }
        if (productId != null) {
            sb.append(" AND t.product_id = ?");
            p.add(productId);
        }
        if (from != null) {
            sb.append(" AND t.created_at >= ?");
            p.add(from.atStartOfDay(zone).toInstant());
        }
        if (to != null) {
            sb.append(" AND t.created_at < ?");
            p.add(to.plusDays(1).atStartOfDay(zone).toInstant());
        }
        return new Where(sb.toString(), p);
    }

    public long count(Where w) {
        return Jdbc.count("SELECT COUNT(*) FROM inventory_transactions t" + w.sql(), w.params().toArray());
    }

    public List<Movement> search(Where w, ZoneId zone, int limit, int offset) {
        List<Object> params = new ArrayList<>();
        params.add(zone.getId());
        params.addAll(w.params());
        params.add(limit);
        params.add(offset);
        return Jdbc.list("""
                SELECT t.product_id, p.name, p.sku, (t.created_at AT TIME ZONE ?) AS local_time, t.transaction_type,
                       t.quantity_change, t.previous_quantity, t.new_quantity, t.reference_type, t.reference_id,
                       u.full_name, t.notes
                FROM inventory_transactions t
                JOIN products p ON p.id = t.product_id
                JOIN users u ON u.id = t.user_id
                """ + w.sql() + " ORDER BY t.created_at DESC, t.id DESC LIMIT ? OFFSET ?",
                rs -> new Movement(rs.getLong(1), rs.getString(2), rs.getString(3), Jdbc.localTime(rs, "local_time"),
                        rs.getString(5), rs.getInt(6), rs.getInt(7), rs.getInt(8), rs.getString(9),
                        Jdbc.getLong(rs, "reference_id"), rs.getString(11), rs.getString(12)),
                params.toArray());
    }

    /** {product name, stock} locked for an adjustment. */
    public java.util.Optional<Object[]> lockProduct(Connection c, long productId) throws SQLException {
        return Jdbc.one(c, "SELECT name, stock_quantity, active FROM products WHERE id = ? FOR UPDATE",
                rs -> new Object[]{rs.getString(1), rs.getInt(2), rs.getBoolean(3)}, productId);
    }

    public void setStock(Connection c, long productId, int qty) throws SQLException {
        Jdbc.update(c, "UPDATE products SET stock_quantity = ? WHERE id = ?", qty, productId);
    }
}
