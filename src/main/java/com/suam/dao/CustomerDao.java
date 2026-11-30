package com.suam.dao;

import com.suam.model.Customer;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerDao {

    private static final String SELECT = """
            SELECT c.id, c.full_name, c.email, c.phone,
                   (c.created_at AT TIME ZONE ?) AS created_local,
                   COUNT(s.id) FILTER (WHERE s.status = 'COMPLETED')                    AS orders,
                   COALESCE(SUM(s.total_amount) FILTER (WHERE s.status = 'COMPLETED'), 0) AS spent,
                   (MAX(s.created_at) FILTER (WHERE s.status = 'COMPLETED') AT TIME ZONE ?) AS last_local
            FROM customers c
            LEFT JOIN sales s ON s.customer_id = c.id
            """;

    private static Customer map(ResultSet rs) throws SQLException {
        Customer c = new Customer();
        c.setId(rs.getLong("id"));
        c.setFullName(rs.getString("full_name"));
        c.setEmail(rs.getString("email"));
        c.setPhone(rs.getString("phone"));
        c.setCreatedAt(Jdbc.localTime(rs, "created_local"));
        c.setOrders(rs.getLong("orders"));
        c.setTotalSpent(rs.getBigDecimal("spent"));
        c.setLastPurchase(Jdbc.localTime(rs, "last_local"));
        return c;
    }

    private record Where(String sql, List<Object> params) {
    }

    private static Where where(String q) {
        if (q == null) return new Where("", List.of());
        String like = Jdbc.like(q);
        return new Where(" WHERE (c.full_name ILIKE ? OR c.email ILIKE ? OR c.phone ILIKE ?)", List.of(like, like, like));
    }

    public long count(String q) {
        Where w = where(q);
        return Jdbc.count("SELECT COUNT(*) FROM customers c" + w.sql(), w.params().toArray());
    }

    public List<Customer> search(String q, String sort, ZoneId zone, int limit, int offset) {
        Where w = where(q);
        String order = switch (sort) {
            case "spent" -> "spent DESC, c.full_name";
            case "recent" -> "MAX(s.created_at) DESC NULLS LAST, c.full_name";
            case "newest" -> "c.created_at DESC";
            default -> "lower(c.full_name)";
        };
        List<Object> params = new ArrayList<>(List.of(zone.getId(), zone.getId()));
        params.addAll(w.params());
        params.add(limit);
        params.add(offset);
        return Jdbc.list(SELECT + w.sql() + " GROUP BY c.id ORDER BY " + order + " LIMIT ? OFFSET ?",
                CustomerDao::map, params.toArray());
    }

    public Optional<Customer> findById(long id, ZoneId zone) {
        return Jdbc.one(SELECT + " WHERE c.id = ? GROUP BY c.id", CustomerDao::map, zone.getId(), zone.getId(), id);
    }

    /** Lightweight lookup for the checkout customer picker. */
    public List<Customer> quickSearch(String q, ZoneId zone, int limit) {
        return search(q, "recent", zone, limit, 0);
    }

    public boolean emailTaken(String email, Long excludeId) {
        if (email == null) return false;
        return Jdbc.count("SELECT COUNT(*) FROM customers WHERE lower(email) = lower(?) AND id <> ?",
                email, excludeId == null ? -1L : excludeId) > 0;
    }

    public long insert(String name, String email, String phone) {
        return Jdbc.insert("INSERT INTO customers (full_name, email, phone) VALUES (?, ?, ?) RETURNING id",
                name, email, phone);
    }

    public void update(long id, String name, String email, String phone) {
        Jdbc.update("UPDATE customers SET full_name = ?, email = ?, phone = ? WHERE id = ?", name, email, phone, id);
    }
}
