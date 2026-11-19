package com.suam.dao;

import com.suam.config.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Appends rows to audit_logs. The database role can only INSERT/SELECT here,
 * and a trigger blocks UPDATE/DELETE for everyone.
 *
 * Never pass passwords, hashes, session ids or tokens in {@code details}.
 */
public class AuditLogDao {

    private static final Logger LOG = Logger.getLogger(AuditLogDao.class.getName());

    public void log(Long userId, String action, String entityType, Long entityId, String details, String ip) {
        String sql = "INSERT INTO audit_logs (user_id, action, entity_type, entity_id, details, ip_address) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId == null) ps.setNull(1, Types.BIGINT); else ps.setLong(1, userId);
            ps.setString(2, action);
            ps.setString(3, entityType);
            if (entityId == null) ps.setNull(4, Types.BIGINT); else ps.setLong(4, entityId);
            ps.setString(5, truncate(details, 500));
            ps.setString(6, truncate(ip, 45));
            ps.executeUpdate();
        } catch (SQLException e) {
            // Auditing must not break the user's request, but the failure must be visible to operators.
            LOG.log(Level.SEVERE, "Could not write audit log entry for action " + action, e);
        }
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
