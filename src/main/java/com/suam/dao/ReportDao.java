package com.suam.dao;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Report queries. Revenue figures count COMPLETED sales only — the same definition as the
 * dashboard (docs/METRICS.md).
 */
public class ReportDao {

    /** A label + numbers row for the breakdown tables. */
    public static class Row {
        private final String label;
        private final String sub;
        private final long count;
        private final long units;
        private final BigDecimal amount;
        private double sharePct;

        public Row(String label, String sub, long count, long units, BigDecimal amount) {
            this.label = label;
            this.sub = sub;
            this.count = count;
            this.units = units;
            this.amount = amount == null ? BigDecimal.ZERO : amount;
        }

        public String getLabel() { return label; }
        public String getSub() { return sub; }
        public long getCount() { return count; }
        public long getUnits() { return units; }
        public BigDecimal getAmount() { return amount; }
        public double getSharePct() { return sharePct; }
        public void setSharePct(double sharePct) { this.sharePct = sharePct; }
    }

    public record Summary(BigDecimal revenue, long sales, long units, long cancelled, BigDecimal cancelledValue) {
        public BigDecimal getRevenue() { return revenue; }
        public long getSales() { return sales; }
        public long getUnits() { return units; }
        public long getCancelled() { return cancelled; }
        public BigDecimal getCancelledValue() { return cancelledValue; }
        public BigDecimal getAverage() {
            return sales == 0 ? BigDecimal.ZERO : revenue.divide(BigDecimal.valueOf(sales), 2, java.math.RoundingMode.HALF_UP);
        }
    }

    private static Object[] range(LocalDate from, LocalDate to, ZoneId zone) {
        Instant f = from.atStartOfDay(zone).toInstant();
        Instant t = to.plusDays(1).atStartOfDay(zone).toInstant();
        return new Object[]{f, t};
    }

    public Summary summary(LocalDate from, LocalDate to, ZoneId zone) {
        Object[] r = range(from, to, zone);
        return Jdbc.one("""
                SELECT COALESCE(SUM(total_amount) FILTER (WHERE status = 'COMPLETED'), 0),
                       COUNT(*) FILTER (WHERE status = 'COMPLETED'),
                       COALESCE((SELECT SUM(si.quantity) FROM sale_items si JOIN sales s2 ON s2.id = si.sale_id
                                 WHERE s2.status = 'COMPLETED' AND s2.created_at >= ? AND s2.created_at < ?), 0),
                       COUNT(*) FILTER (WHERE status = 'CANCELLED'),
                       COALESCE(SUM(total_amount) FILTER (WHERE status = 'CANCELLED'), 0)
                FROM sales WHERE created_at >= ? AND created_at < ?
                """, rs -> new Summary(rs.getBigDecimal(1), rs.getLong(2), rs.getLong(3), rs.getLong(4), rs.getBigDecimal(5)),
                r[0], r[1], r[0], r[1]).orElseThrow();
    }

    /** Revenue per business day, every day in the range present (zeros included). */
    public Map<LocalDate, BigDecimal> daily(LocalDate from, LocalDate to, ZoneId zone) {
        Object[] r = range(from, to, zone);
        Map<LocalDate, BigDecimal> out = new LinkedHashMap<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) out.put(d, BigDecimal.ZERO);
        Jdbc.list("SELECT (created_at AT TIME ZONE ?)::date AS d, SUM(total_amount) FROM sales "
                        + "WHERE status = 'COMPLETED' AND created_at >= ? AND created_at < ? GROUP BY d",
                rs -> out.put(rs.getObject(1, LocalDate.class), rs.getBigDecimal(2)), zone.getId(), r[0], r[1]);
        return out;
    }

    private static final String LINES = """
            FROM sale_items si
            JOIN sales s ON s.id = si.sale_id AND s.status = 'COMPLETED' AND s.created_at >= ? AND s.created_at < ?
            JOIN products p ON p.id = si.product_id
            JOIN categories c ON c.id = p.category_id
            """;

    public List<Row> bestSellers(LocalDate from, LocalDate to, ZoneId zone, int limit) {
        Object[] r = range(from, to, zone);
        return Jdbc.list("SELECT p.name, p.sku, COUNT(DISTINCT s.id), SUM(si.quantity), SUM(si.line_total) " + LINES
                        + " GROUP BY p.id ORDER BY SUM(si.quantity) DESC, SUM(si.line_total) DESC LIMIT ?",
                rs -> new Row(rs.getString(1), rs.getString(2), rs.getLong(3), rs.getLong(4), rs.getBigDecimal(5)),
                r[0], r[1], limit);
    }

    public List<Row> byCategory(LocalDate from, LocalDate to, ZoneId zone) {
        Object[] r = range(from, to, zone);
        return Jdbc.list("SELECT c.name, NULL, COUNT(DISTINCT s.id), SUM(si.quantity), SUM(si.line_total) " + LINES
                        + " GROUP BY c.id ORDER BY SUM(si.line_total) DESC",
                rs -> new Row(rs.getString(1), null, rs.getLong(3), rs.getLong(4), rs.getBigDecimal(5)), r[0], r[1]);
    }

    public List<Row> byPayment(LocalDate from, LocalDate to, ZoneId zone) {
        Object[] r = range(from, to, zone);
        return Jdbc.list("SELECT payment_method, COUNT(*), SUM(total_amount) FROM sales WHERE status = 'COMPLETED' "
                        + "AND created_at >= ? AND created_at < ? GROUP BY payment_method ORDER BY SUM(total_amount) DESC",
                rs -> new Row(switch (rs.getString(1)) {
                    case "CASH" -> "Cash";
                    case "CARD" -> "Card";
                    default -> "Other";
                }, null, rs.getLong(2), 0, rs.getBigDecimal(3)), r[0], r[1]);
    }

    public List<Row> byStaff(LocalDate from, LocalDate to, ZoneId zone) {
        Object[] r = range(from, to, zone);
        return Jdbc.list("SELECT u.full_name, COUNT(*), SUM(s.total_amount) FROM sales s JOIN users u ON u.id = s.processed_by "
                        + "WHERE s.status = 'COMPLETED' AND s.created_at >= ? AND s.created_at < ? "
                        + "GROUP BY u.id ORDER BY SUM(s.total_amount) DESC",
                rs -> new Row(rs.getString(1), null, rs.getLong(2), 0, rs.getBigDecimal(3)), r[0], r[1]);
    }

    /** Current stock by category: products, units on hand, retail value, low and out counts. */
    public List<Object[]> inventoryByCategory() {
        return Jdbc.list("""
                SELECT c.name, COUNT(p.id), COALESCE(SUM(p.stock_quantity), 0),
                       COALESCE(SUM(p.stock_quantity * p.price), 0),
                       COUNT(p.id) FILTER (WHERE p.stock_quantity > 0 AND p.stock_quantity <= p.reorder_level),
                       COUNT(p.id) FILTER (WHERE p.stock_quantity = 0)
                FROM categories c LEFT JOIN products p ON p.category_id = c.id AND p.active
                WHERE c.active GROUP BY c.id ORDER BY lower(c.name)
                """, rs -> new Object[]{rs.getString(1), rs.getLong(2), rs.getLong(3), rs.getBigDecimal(4),
                rs.getLong(5), rs.getLong(6)});
    }

    // ------------------------------------------------------------------ CSV sources

    public List<List<Object>> salesCsv(LocalDate from, LocalDate to, ZoneId zone) {
        Object[] r = range(from, to, zone);
        return Jdbc.list("""
                SELECT 'S-' || s.id, to_char(s.created_at AT TIME ZONE ?, 'YYYY-MM-DD'), to_char(s.created_at AT TIME ZONE ?, 'HH24:MI'),
                       COALESCE(c.full_name, 'Walk-in'),
                       (SELECT SUM(quantity) FROM sale_items WHERE sale_id = s.id), s.total_amount, s.currency,
                       s.payment_method, s.status, u.full_name
                FROM sales s LEFT JOIN customers c ON c.id = s.customer_id JOIN users u ON u.id = s.processed_by
                WHERE s.created_at >= ? AND s.created_at < ? ORDER BY s.created_at
                """, rs -> List.<Object>of(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                rs.getLong(5), rs.getBigDecimal(6), rs.getString(7), rs.getString(8), rs.getString(9), rs.getString(10)),
                zone.getId(), zone.getId(), r[0], r[1]);
    }

    public List<List<Object>> inventoryCsv() {
        return Jdbc.list("""
                SELECT p.sku, p.name, c.name, p.price, p.stock_quantity, p.reorder_level,
                       CASE WHEN p.stock_quantity = 0 THEN 'Out of stock'
                            WHEN p.stock_quantity <= p.reorder_level THEN 'Low stock' ELSE 'In stock' END,
                       p.stock_quantity * p.price
                FROM products p JOIN categories c ON c.id = p.category_id
                WHERE p.active ORDER BY c.name, p.name
                """, rs -> List.<Object>of(rs.getString(1), rs.getString(2), rs.getString(3), rs.getBigDecimal(4),
                rs.getInt(5), rs.getInt(6), rs.getString(7), rs.getBigDecimal(8)));
    }
}
