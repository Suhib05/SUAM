package com.suam.dao;

import com.suam.config.Database;
import com.suam.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** The two numbers the app shell shows on every page: stock alerts (bell) and pending sign-ups. */
public class ShellDao {

    public record Counts(long attention, long pendingUsers) {
    }

    public Counts counts() {
        String sql = """
                SELECT (SELECT COUNT(*) FROM products WHERE active AND stock_quantity <= reorder_level),
                       (SELECT COUNT(*) FROM users WHERE pending)
                """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new Counts(rs.getLong(1), rs.getLong(2));
        } catch (SQLException e) {
            throw new DataAccessException("shell counts failed", e);
        }
    }
}
