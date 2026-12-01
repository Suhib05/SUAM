package com.suam.dao;

import com.suam.model.PurchaseOrder;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PurchaseOrderDao {

    private static final String SELECT = """
            SELECT po.id, po.supplier_id, s.company_name, po.status, po.order_date, po.expected_date,
                   po.total_amount, po.notes, u.full_name AS created_by, (po.created_at AT TIME ZONE ?) AS created_local,
                   COALESCE((SELECT SUM(quantity_ordered) FROM purchase_order_items WHERE purchase_order_id = po.id), 0) AS ordered,
                   COALESCE((SELECT SUM(quantity_received) FROM purchase_order_items WHERE purchase_order_id = po.id), 0) AS received
            FROM purchase_orders po
            JOIN suppliers s ON s.id = po.supplier_id
            JOIN users u ON u.id = po.created_by
            """;

    private static PurchaseOrder map(ResultSet rs) throws SQLException {
        PurchaseOrder po = new PurchaseOrder();
        po.setId(rs.getLong("id"));
        po.setSupplierId(rs.getLong("supplier_id"));
        po.setSupplierName(rs.getString("company_name"));
        po.setStatus(rs.getString("status"));
        po.setOrderDate(rs.getObject("order_date", LocalDate.class));
        po.setExpectedDate(rs.getObject("expected_date", LocalDate.class));
        po.setTotal(rs.getBigDecimal("total_amount"));
        po.setNotes(rs.getString("notes"));
        po.setCreatedBy(rs.getString("created_by"));
        po.setCreatedAt(Jdbc.localTime(rs, "created_local"));
        po.setUnitsOrdered(rs.getLong("ordered"));
        po.setUnitsReceived(rs.getLong("received"));
        return po;
    }

    /** status: all | open | DRAFT | ORDERED | PARTIALLY_RECEIVED | RECEIVED | CANCELLED (validated by the service). */
    public List<PurchaseOrder> search(String status, Long supplierId, String q, ZoneId zone) {
        StringBuilder w = new StringBuilder(" WHERE TRUE");
        List<Object> p = new ArrayList<>();
        p.add(zone.getId());
        if ("open".equals(status)) {
            w.append(" AND po.status IN ('DRAFT', 'ORDERED', 'PARTIALLY_RECEIVED')");
        } else if (status != null && !"all".equals(status)) {
            w.append(" AND po.status = ?");
            p.add(status);
        }
        if (supplierId != null) {
            w.append(" AND po.supplier_id = ?");
            p.add(supplierId);
        }
        if (q != null) {
            String digits = q.replaceFirst("(?i)^po-?", "");
            if (digits.matches("\\d{1,12}")) {
                w.append(" AND (po.id = ? OR s.company_name ILIKE ?)");
                p.add(Long.parseLong(digits));
            } else {
                w.append(" AND s.company_name ILIKE ?");
            }
            p.add(Jdbc.like(q));
        }
        return Jdbc.list(SELECT + w + " ORDER BY po.created_at DESC, po.id DESC LIMIT 200", PurchaseOrderDao::map, p.toArray());
    }

    public Map<String, Long> statusCounts() {
        Map<String, Long> m = new LinkedHashMap<>();
        for (String s : List.of("open", "DRAFT", "ORDERED", "PARTIALLY_RECEIVED", "RECEIVED", "CANCELLED", "all")) m.put(s, 0L);
        Jdbc.list("SELECT status, COUNT(*) FROM purchase_orders GROUP BY status", rs -> {
            m.put(rs.getString(1), rs.getLong(2));
            return null;
        });
        m.put("open", m.get("DRAFT") + m.get("ORDERED") + m.get("PARTIALLY_RECEIVED"));
        m.put("all", m.get("open") + m.get("RECEIVED") + m.get("CANCELLED"));
        return m;
    }

    public Optional<PurchaseOrder> find(long id, ZoneId zone) {
        Optional<PurchaseOrder> po = Jdbc.one(SELECT + " WHERE po.id = ?", PurchaseOrderDao::map, zone.getId(), id);
        po.ifPresent(p -> {
            p.setLines(Jdbc.list("""
                    SELECT i.id, i.product_id, pr.sku, pr.name, i.quantity_ordered, i.quantity_received, i.unit_cost, pr.stock_quantity
                    FROM purchase_order_items i JOIN products pr ON pr.id = i.product_id
                    WHERE i.purchase_order_id = ? ORDER BY i.id
                    """, rs -> new PurchaseOrder.Line(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4),
                    rs.getInt(5), rs.getInt(6), rs.getBigDecimal(7), rs.getInt(8)), id));
            p.setReceipts(Jdbc.list("""
                    SELECT r.id, (r.received_at AT TIME ZONE ?) AS at_local, u.full_name, r.notes,
                           string_agg(pr.name || ' ×' || ri.quantity_received, ', ' ORDER BY ri.id) AS summary,
                           SUM(ri.quantity_received) AS units
                    FROM purchase_order_receipts r
                    JOIN users u ON u.id = r.received_by
                    JOIN purchase_order_receipt_items ri ON ri.receipt_id = r.id
                    JOIN purchase_order_items i ON i.id = ri.purchase_order_item_id
                    JOIN products pr ON pr.id = i.product_id
                    WHERE r.purchase_order_id = ?
                    GROUP BY r.id, u.full_name ORDER BY r.received_at DESC
                    """, rs -> new PurchaseOrder.Receipt(rs.getLong(1), Jdbc.localTime(rs, "at_local"), rs.getString(3),
                    rs.getString(4), rs.getString(5), rs.getLong(6)), zone.getId(), id));
        });
        return po;
    }

    public long insert(long supplierId, long userId, LocalDate expected, String notes) {
        return Jdbc.insert("INSERT INTO purchase_orders (supplier_id, created_by, expected_date, notes) VALUES (?, ?, ?, ?) RETURNING id",
                supplierId, userId, expected, notes);
    }

    public void updateHeader(long id, long supplierId, LocalDate expected, String notes) {
        Jdbc.update("UPDATE purchase_orders SET supplier_id = ?, expected_date = ?, notes = ? WHERE id = ?",
                supplierId, expected, notes, id);
    }

    /**
     * Adds a product line, or increases the quantity if the product is already on the order.
     * Only touches DRAFT orders — the status check is part of the statement, so a line can't
     * slip onto an order that was placed a moment earlier.
     *
     * @return false if the order is no longer a draft
     */
    public boolean addLine(long poId, long productId, int qty, BigDecimal cost) {
        int n = Jdbc.update("""
                INSERT INTO purchase_order_items (purchase_order_id, product_id, quantity_ordered, unit_cost)
                SELECT ?, ?, ?, ? WHERE EXISTS (SELECT 1 FROM purchase_orders WHERE id = ? AND status = 'DRAFT')
                ON CONFLICT (purchase_order_id, product_id)
                DO UPDATE SET quantity_ordered = purchase_order_items.quantity_ordered + EXCLUDED.quantity_ordered,
                              unit_cost = EXCLUDED.unit_cost
                """, poId, productId, qty, cost, poId);
        recomputeTotal(poId);
        return n == 1;
    }

    /** Removes a line from a DRAFT order only. @return false if nothing was removed */
    public boolean removeLine(long poId, long lineId) {
        int n = Jdbc.update("""
                DELETE FROM purchase_order_items i
                USING purchase_orders po
                WHERE i.id = ? AND i.purchase_order_id = ? AND i.quantity_received = 0
                  AND po.id = i.purchase_order_id AND po.status = 'DRAFT'
                """, lineId, poId);
        recomputeTotal(poId);
        return n == 1;
    }

    private void recomputeTotal(long poId) {
        Jdbc.update("UPDATE purchase_orders SET total_amount = COALESCE((SELECT SUM(quantity_ordered * unit_cost) "
                + "FROM purchase_order_items WHERE purchase_order_id = ?), 0) WHERE id = ?", poId, poId);
    }

    public int setStatus(long id, String from, String to, boolean stampOrderDate) {
        return Jdbc.update("UPDATE purchase_orders SET status = ?" + (stampOrderDate ? ", order_date = CURRENT_DATE" : "")
                + " WHERE id = ? AND status = ?", to, id, from);
    }

    // ------------------------------------------------------------------ receiving (inside a transaction)

    public Optional<String> lockStatus(Connection c, long id) throws SQLException {
        return Jdbc.one(c, "SELECT status FROM purchase_orders WHERE id = ? FOR UPDATE", rs -> rs.getString(1), id);
    }

    /** {line id, product id, ordered, received} for every line, locked. */
    public List<long[]> lockLines(Connection c, long poId) throws SQLException {
        return Jdbc.list(c, "SELECT id, product_id, quantity_ordered, quantity_received FROM purchase_order_items "
                        + "WHERE purchase_order_id = ? ORDER BY product_id FOR UPDATE",
                rs -> new long[]{rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4)}, poId);
    }

    public long insertReceipt(Connection c, long poId, long userId, String notes) throws SQLException {
        return Jdbc.insert(c, "INSERT INTO purchase_order_receipts (purchase_order_id, received_by, notes) VALUES (?, ?, ?) RETURNING id",
                poId, userId, notes);
    }

    public void insertReceiptItem(Connection c, long receiptId, long lineId, int qty) throws SQLException {
        Jdbc.update(c, "INSERT INTO purchase_order_receipt_items (receipt_id, purchase_order_item_id, quantity_received) VALUES (?, ?, ?)",
                receiptId, lineId, qty);
        Jdbc.update(c, "UPDATE purchase_order_items SET quantity_received = quantity_received + ? WHERE id = ?", qty, lineId);
    }

    public void setStatus(Connection c, long id, String status) throws SQLException {
        Jdbc.update(c, "UPDATE purchase_orders SET status = ? WHERE id = ?", status, id);
    }
}
