package com.suam.dao;

import com.suam.config.Database;
import com.suam.exception.DataAccessException;
import com.suam.model.Role;
import com.suam.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

/** JDBC access to the users table. All SQL is parameterised. */
public class UserDao {

    private static final String COLUMNS =
            "id, full_name, email, password_hash, role, active, session_version, last_login_at";

    public Optional<User> findByEmail(String email) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE email = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("findByEmail failed", e);
        }
    }

    public Optional<User> findById(long id) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("findById failed", e);
        }
    }

    /** What the authentication filter needs to know on every request. */
    public record SessionState(boolean active, int sessionVersion) {
    }

    /** Lightweight per-request check used by the authentication filter. */
    public Optional<SessionState> findSessionState(long id) {
        String sql = "SELECT active, session_version FROM users WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new SessionState(rs.getBoolean(1), rs.getInt(2)));
            }
        } catch (SQLException e) {
            throw new DataAccessException("findSessionState failed", e);
        }
    }

    public boolean activeAdminExists() {
        String sql = "SELECT EXISTS (SELECT 1 FROM users WHERE role = 'ADMIN' AND active)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getBoolean(1);
        } catch (SQLException e) {
            throw new DataAccessException("activeAdminExists failed", e);
        }
    }

    /**
     * Creates the first administrator atomically. An advisory lock serialises
     * concurrent setup attempts, so at most one can ever succeed.
     *
     * @return the new user id, or empty if an active admin already exists
     */
    public Optional<Long> insertInitialAdmin(String fullName, String email, String passwordHash) {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement lock = c.prepareStatement("SELECT pg_advisory_xact_lock(724001)")) {
                    lock.execute();
                }
                try (PreparedStatement check = c.prepareStatement(
                        "SELECT EXISTS (SELECT 1 FROM users WHERE role = 'ADMIN' AND active)");
                     ResultSet rs = check.executeQuery()) {
                    rs.next();
                    if (rs.getBoolean(1)) {
                        c.rollback();
                        return Optional.empty();
                    }
                }
                long id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO users (full_name, email, password_hash, role) VALUES (?, ?, ?, 'ADMIN') RETURNING id")) {
                    ps.setString(1, fullName);
                    ps.setString(2, email);
                    ps.setString(3, passwordHash);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        id = rs.getLong(1);
                    }
                }
                c.commit();
                return Optional.of(id);
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("insertInitialAdmin failed", e);
        }
    }

    public void touchLastLogin(long id) {
        String sql = "UPDATE users SET last_login_at = now() WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("touchLastLogin failed", e);
        }
    }

    /**
     * Changes a password and bumps session_version, which logs out every existing
     * session of that user on its next request (security test ST-020).
     */
    public void updatePassword(long id, String newHash) {
        String sql = "UPDATE users SET password_hash = ?, session_version = session_version + 1 WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, newHash);
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("updatePassword failed", e);
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRole(Role.valueOf(rs.getString("role")));
        u.setActive(rs.getBoolean("active"));
        u.setSessionVersion(rs.getInt("session_version"));
        u.setLastLoginAt(rs.getObject("last_login_at", OffsetDateTime.class));
        return u;
    }
}
