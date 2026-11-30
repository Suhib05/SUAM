package com.suam.dao;

import com.suam.model.Supplier;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SupplierDao {

    private static final String SELECT = """
            SELECT s.id, s.company_name, s.contact_name, s.email, s.phone, s.address, s.active,
                   COUNT(po.id) FILTER (WHERE po.status <> 'CANCELLED') AS orders,
                   COUNT(po.id) FILTER (WHERE po.status IN ('ORDERED', 'PARTIALLY_RECEIVED')) AS open_orders,
                   COALESCE(SUM(po.total_amount) FILTER (WHERE po.status NOT IN ('DRAFT', 'CANCELLED')), 0) AS ordered
            FROM suppliers s
            LEFT JOIN purchase_orders po ON po.supplier_id = s.id
            """;

    private static Supplier map(ResultSet rs) throws SQLException {
        Supplier s = new Supplier();
        s.setId(rs.getLong("id"));
        s.setCompanyName(rs.getString("company_name"));
        s.setContactName(rs.getString("contact_name"));
        s.setEmail(rs.getString("email"));
        s.setPhone(rs.getString("phone"));
        s.setAddress(rs.getString("address"));
        s.setActive(rs.getBoolean("active"));
        s.setOrders(rs.getLong("orders"));
        s.setOpenOrders(rs.getLong("open_orders"));
        s.setTotalOrdered(rs.getBigDecimal("ordered"));
        return s;
    }

    public List<Supplier> search(String q, String status) {
        StringBuilder where = new StringBuilder(" WHERE ");
        where.append("inactive".equals(status) ? "NOT s.active" : "all".equals(status) ? "TRUE" : "s.active");
        List<Object> params = new ArrayList<>();
        if (q != null) {
            where.append(" AND (s.company_name ILIKE ? OR s.contact_name ILIKE ? OR s.email ILIKE ?)");
            String like = Jdbc.like(q);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        return Jdbc.list(SELECT + where + " GROUP BY s.id ORDER BY lower(s.company_name)", SupplierDao::map, params.toArray());
    }

    public long[] statusCounts() {
        return Jdbc.one("SELECT COUNT(*) FILTER (WHERE active), COUNT(*) FILTER (WHERE NOT active) FROM suppliers",
                rs -> new long[]{rs.getLong(1), rs.getLong(2)}).orElse(new long[]{0, 0});
    }

    public Optional<Supplier> findById(long id) {
        return Jdbc.one(SELECT + " WHERE s.id = ? GROUP BY s.id", SupplierDao::map, id);
    }

    public long insert(Supplier s) {
        return Jdbc.insert("INSERT INTO suppliers (company_name, contact_name, email, phone, address) "
                + "VALUES (?, ?, ?, ?, ?) RETURNING id", s.getCompanyName(), s.getContactName(), s.getEmail(),
                s.getPhone(), s.getAddress());
    }

    public void update(Supplier s) {
        Jdbc.update("UPDATE suppliers SET company_name = ?, contact_name = ?, email = ?, phone = ?, address = ? WHERE id = ?",
                s.getCompanyName(), s.getContactName(), s.getEmail(), s.getPhone(), s.getAddress(), s.getId());
    }

    public boolean setActive(long id, boolean active) {
        return Jdbc.update("UPDATE suppliers SET active = ? WHERE id = ? AND active <> ?", active, id, active) == 1;
    }
}
