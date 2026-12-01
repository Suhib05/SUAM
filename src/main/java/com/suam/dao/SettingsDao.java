package com.suam.dao;

import com.suam.config.Database;
import com.suam.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Key/value business settings (name, address, receipt footer …). */
public class SettingsDao {

    public Map<String, String> all() {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT key, value FROM app_settings ORDER BY key");
             ResultSet rs = ps.executeQuery()) {
            Map<String, String> out = new LinkedHashMap<>();
            while (rs.next()) {
                out.put(rs.getString(1), rs.getString(2));
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("settings read failed", e);
        }
    }

    public void saveAll(Map<String, String> values, long userId) {
        String sql = """
                INSERT INTO app_settings (key, value, updated_by, updated_at) VALUES (?, ?, ?, now())
                ON CONFLICT (key) DO UPDATE SET value = EXCLUDED.value, updated_by = EXCLUDED.updated_by, updated_at = now()
                """;
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (Map.Entry<String, String> e : values.entrySet()) {
                    ps.setString(1, e.getKey());
                    ps.setString(2, e.getValue());
                    ps.setLong(3, userId);
                    ps.addBatch();
                }
                ps.executeBatch();
                c.commit();
            } catch (SQLException | RuntimeException | Error e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("settings save failed", e);
        }
    }
}
