package com.suam.dao;

import com.suam.config.Database;
import com.suam.exception.DataAccessException;
import com.suam.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CategoryDao {

    private static final String SELECT = """
            SELECT c.id, c.name, c.description, c.active,
                   (SELECT COUNT(*) FROM products p WHERE p.category_id = c.id AND p.active) AS product_count
            FROM categories c
            """;

    public List<Category> findAll() {
        return query(SELECT + " ORDER BY c.active DESC, lower(c.name)");
    }

    public List<Category> findActive() {
        return query(SELECT + " WHERE c.active ORDER BY lower(c.name)");
    }

    public Optional<Category> findById(long id) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + " WHERE c.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("findById failed", e);
        }
    }

    public boolean nameExists(String name, Long excludeId) {
        String sql = "SELECT EXISTS (SELECT 1 FROM categories WHERE lower(name) = lower(?) AND id <> ?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setLong(2, excludeId == null ? -1 : excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("nameExists failed", e);
        }
    }

    public long insert(String name, String description) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO categories (name, description) VALUES (?, ?) RETURNING id")) {
            ps.setString(1, name);
            if (description == null) ps.setNull(2, Types.VARCHAR); else ps.setString(2, description);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("insert category failed", e);
        }
    }

    public void update(long id, String name, String description) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE categories SET name = ?, description = ? WHERE id = ?")) {
            ps.setString(1, name);
            if (description == null) ps.setNull(2, Types.VARCHAR); else ps.setString(2, description);
            ps.setLong(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("update category failed", e);
        }
    }

    public boolean setActive(long id, boolean active) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE categories SET active = ? WHERE id = ? AND active <> ?")) {
            ps.setBoolean(1, active);
            ps.setLong(2, id);
            ps.setBoolean(3, active);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("setActive category failed", e);
        }
    }

    private List<Category> query(String sql) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Category> out = new ArrayList<>();
            while (rs.next()) {
                out.add(map(rs));
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("category query failed", e);
        }
    }

    private static Category map(ResultSet rs) throws SQLException {
        Category cat = new Category();
        cat.setId(rs.getLong("id"));
        cat.setName(rs.getString("name"));
        cat.setDescription(rs.getString("description"));
        cat.setActive(rs.getBoolean("active"));
        cat.setProductCount(rs.getLong("product_count"));
        return cat;
    }
}
