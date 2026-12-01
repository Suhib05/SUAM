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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** JDBC access to the users table. All SQL is parameterised. */
public class UserDao {

    private static final String COLUMNS =
            "id, full_name, email, password_hash, role, active, session_version, last_login_at, "
            + "pending, requested_at, created_at";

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
    public record SessionState(boolean active, int sessionVersion, Role role) {
    }

    /** Lightweight per-request check used by the authentication filter. */
    public Optional<SessionState> findSessionState(long id) {
        String sql = "SELECT active, session_version, role FROM users WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new SessionState(rs.getBoolean(1), rs.getInt(2), Role.valueOf(rs.getString(3))));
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
            } catch (SQLException | RuntimeException | Error e) {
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
    public int updatePassword(long id, String newHash) {
        String sql = "UPDATE users SET password_hash = ?, session_version = session_version + 1 "
                + "WHERE id = ? RETURNING session_version";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, newHash);
            ps.setLong(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DataAccessException("updatePassword: no user " + id, null);
                }
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("updatePassword failed", e);
        }
    }

    // ------------------------------------------------------------------ account requests & admin

    /** Self-service sign-up: an inactive, pending STAFF account an Admin must approve. */
    public long insertPending(String fullName, String email, String passwordHash) {
        String sql = "INSERT INTO users (full_name, email, password_hash, role, active, pending, requested_at) "
                + "VALUES (?, ?, ?, 'STAFF', FALSE, TRUE, now()) RETURNING id";
        return insertReturningId(sql, fullName, email, passwordHash);
    }

    /** Admin-created account, active immediately. */
    public long insertActive(String fullName, String email, String passwordHash, Role role) {
        String sql = "INSERT INTO users (full_name, email, password_hash, role) VALUES (?, ?, ?, ?) RETURNING id";
        return insertReturningId(sql, fullName, email, passwordHash, role.name());
    }

    private long insertReturningId(String sql, String... values) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                ps.setString(i + 1, values[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new com.suam.exception.ValidationException("An account with this email already exists.");
            }
            throw new DataAccessException("insert user failed", e);
        }
    }

    /** status: pending | active | inactive | all. Seed/system accounts (*.local) are hidden. */
    public List<User> list(String status, String q) {
        String where = switch (status) {
            case "pending" -> "pending";
            case "inactive" -> "NOT active AND NOT pending";
            case "all" -> "TRUE";
            default -> "active";
        };
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM users WHERE " + where
                + " AND email NOT LIKE '%@suam.local'");
        boolean search = q != null && !q.isBlank();
        if (search) {
            sql.append(" AND (lower(full_name) LIKE ? OR email LIKE ?)");
        }
        sql.append(" ORDER BY pending DESC, requested_at DESC NULLS LAST, lower(full_name)");
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            if (search) {
                String like = "%" + likeEscape(q.strip().toLowerCase()) + "%";
                ps.setString(1, like);
                ps.setString(2, like);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<User> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(map(rs));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new DataAccessException("list users failed", e);
        }
    }

    /** {pending, active, inactive} counts for the tabs. */
    public Map<String, Long> statusCounts() {
        String sql = """
                SELECT COUNT(*) FILTER (WHERE pending)                    AS pending,
                       COUNT(*) FILTER (WHERE active)                     AS active,
                       COUNT(*) FILTER (WHERE NOT active AND NOT pending) AS inactive
                FROM users WHERE email NOT LIKE '%@suam.local'
                """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return Map.of("pending", rs.getLong(1), "active", rs.getLong(2), "inactive", rs.getLong(3));
        } catch (SQLException e) {
            throw new DataAccessException("user statusCounts failed", e);
        }
    }

    public boolean approve(long id, Role role, long approverId) {
        return update("UPDATE users SET pending = FALSE, active = TRUE, role = ?, approved_by = ?, approved_at = now() "
                + "WHERE id = ? AND pending", role.name(), approverId, id) == 1;
    }

    public boolean reject(long id) {
        return update("UPDATE users SET pending = FALSE, active = FALSE WHERE id = ? AND pending", id) == 1;
    }

    /**
     * Updates name, email and role. If the role actually changes, session_version is bumped in
     * the same statement, so every existing session of that user is rejected on its next request
     * and nobody keeps permissions they no longer have. (In an UPDATE the right-hand side sees
     * the row's old values, so {@code role <> ?} compares the old role with the new one.)
     */
    public void updateDetails(long id, String fullName, String email, Role role) {
        update("""
                UPDATE users
                SET full_name = ?, email = ?, role = ?,
                    session_version = session_version + CASE WHEN role <> ? THEN 1 ELSE 0 END
                WHERE id = ?
                """, fullName, email, role.name(), role.name(), id);
    }

    public void updateProfile(long id, String fullName, String email) {
        update("UPDATE users SET full_name = ?, email = ? WHERE id = ?", fullName, email, id);
    }

    /** Deactivating also bumps session_version, so the person is signed out everywhere at once. */
    public boolean setActive(long id, boolean active) {
        String sql = active
                ? "UPDATE users SET active = TRUE WHERE id = ? AND NOT active AND NOT pending"
                : "UPDATE users SET active = FALSE, session_version = session_version + 1 WHERE id = ? AND active";
        return update(sql, id) == 1;
    }

    public long countActiveAdmins() {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND active");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        } catch (SQLException e) {
            throw new DataAccessException("countActiveAdmins failed", e);
        }
    }

    public List<String> activeAdminEmails() {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT email FROM users WHERE role = 'ADMIN' AND active");
             ResultSet rs = ps.executeQuery()) {
            List<String> out = new ArrayList<>();
            while (rs.next()) {
                out.add(rs.getString(1));
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("activeAdminEmails failed", e);
        }
    }

    private int update(String sql, Object... params) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            return ps.executeUpdate();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new com.suam.exception.ValidationException("An account with this email already exists.");
            }
            throw new DataAccessException("user update failed", e);
        }
    }

    static String likeEscape(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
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
        u.setPending(rs.getBoolean("pending"));
        u.setRequestedAt(rs.getObject("requested_at", OffsetDateTime.class));
        u.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return u;
    }
}
