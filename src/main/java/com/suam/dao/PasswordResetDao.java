package com.suam.dao;

import com.suam.config.Database;
import com.suam.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

/** Password reset tokens. Only SHA-256 hashes are stored; tokens are single-use and expire. */
public class PasswordResetDao {

    /** Issues a new token for the user and voids any earlier unused ones. */
    public void issue(long userId, String tokenHash, Instant expiresAt, String ip) {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE password_reset_tokens SET used_at = now() WHERE user_id = ? AND used_at IS NULL")) {
                    ps.setLong(1, userId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO password_reset_tokens (user_id, token_hash, expires_at, requested_ip) VALUES (?, ?, ?, ?)")) {
                    ps.setLong(1, userId);
                    ps.setString(2, tokenHash);
                    ps.setTimestamp(3, Timestamp.from(expiresAt));
                    ps.setString(4, ip);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException | Error e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("issue reset token failed", e);
        }
    }

    /** The user id for a token that exists, is unused, unexpired and belongs to an active account. */
    public Optional<Long> findValidUser(String tokenHash) {
        String sql = """
                SELECT t.user_id FROM password_reset_tokens t
                JOIN users u ON u.id = t.user_id
                WHERE t.token_hash = ? AND t.used_at IS NULL AND t.expires_at > now() AND u.active
                """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getLong(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("findValidUser failed", e);
        }
    }

    /**
     * Atomically consumes the token. Returns the user id only for the single request that
     * wins, so a link can never be used twice even if submitted twice at once.
     */
    public Optional<Long> consume(String tokenHash) {
        String sql = """
                UPDATE password_reset_tokens t SET used_at = now()
                FROM users u
                WHERE t.token_hash = ? AND t.used_at IS NULL AND t.expires_at > now()
                  AND u.id = t.user_id AND u.active
                RETURNING t.user_id
                """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getLong(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("consume token failed", e);
        }
    }
}
