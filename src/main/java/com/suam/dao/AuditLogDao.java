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

    /** Most recent entries, optionally for one user. */
    public java.util.List<com.suam.dto.AuditEntry> recent(Long userId, java.time.ZoneId zone, int limit) {
        String sql = "SELECT a.id, (a.created_at AT TIME ZONE ?) AS local_time, a.user_id, u.full_name, a.action, "
                + "a.entity_type, a.entity_id, a.details, a.ip_address "
                + "FROM audit_logs a LEFT JOIN users u ON u.id = a.user_id "
                + (userId == null ? "" : "WHERE a.user_id = ? ")
                + "ORDER BY a.created_at DESC, a.id DESC LIMIT ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, zone.getId());
            if (userId != null) ps.setLong(i++, userId);
            ps.setInt(i, limit);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                java.util.List<com.suam.dto.AuditEntry> out = new java.util.ArrayList<>();
                while (rs.next()) {
                    long uid = rs.getLong("user_id");
                    Long userIdOrNull = rs.wasNull() ? null : uid;
                    long eid = rs.getLong("entity_id");
                    Long entityIdOrNull = rs.wasNull() ? null : eid;
                    out.add(new com.suam.dto.AuditEntry(rs.getLong("id"),
                            rs.getTimestamp("local_time").toLocalDateTime(), userIdOrNull,
                            rs.getString("full_name"), rs.getString("action"), rs.getString("entity_type"),
                            entityIdOrNull, rs.getString("details"), rs.getString("ip_address")));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new com.suam.exception.DataAccessException("recent audit failed", e);
        }
    }

    /** Filtered, paginated audit search for the Admin audit log page. */
    public long count(String q, java.time.LocalDate from, java.time.LocalDate to, java.time.ZoneId zone) {
        Object[] w = auditWhere(q, from, to, zone);
        return Jdbc.count("SELECT COUNT(*) FROM audit_logs a LEFT JOIN users u ON u.id = a.user_id" + w[0],
                ((java.util.List<?>) w[1]).toArray());
    }

    public java.util.List<com.suam.dto.AuditEntry> search(String q, java.time.LocalDate from, java.time.LocalDate to,
                                                         java.time.ZoneId zone, int limit, int offset) {
        Object[] w = auditWhere(q, from, to, zone);
        java.util.List<Object> params = new java.util.ArrayList<>();
        params.add(zone.getId());
        params.addAll((java.util.List<?>) w[1]);
        params.add(limit);
        params.add(offset);
        return Jdbc.list("SELECT a.id, (a.created_at AT TIME ZONE ?) AS local_time, a.user_id, u.full_name, a.action, "
                        + "a.entity_type, a.entity_id, a.details, a.ip_address "
                        + "FROM audit_logs a LEFT JOIN users u ON u.id = a.user_id" + w[0]
                        + " ORDER BY a.created_at DESC, a.id DESC LIMIT ? OFFSET ?",
                rs -> new com.suam.dto.AuditEntry(rs.getLong("id"), Jdbc.localTime(rs, "local_time"),
                        Jdbc.getLong(rs, "user_id"), rs.getString("full_name"), rs.getString("action"),
                        rs.getString("entity_type"), Jdbc.getLong(rs, "entity_id"), rs.getString("details"),
                        rs.getString("ip_address")),
                params.toArray());
    }

    private static Object[] auditWhere(String q, java.time.LocalDate from, java.time.LocalDate to, java.time.ZoneId zone) {
        StringBuilder sb = new StringBuilder(" WHERE TRUE");
        java.util.List<Object> p = new java.util.ArrayList<>();
        if (q != null) {
            sb.append(" AND (a.action ILIKE ? OR a.details ILIKE ? OR u.full_name ILIKE ? OR a.ip_address ILIKE ?)");
            String like = Jdbc.like(q);
            String actionLike = Jdbc.like(q.strip().replace(' ', '_'));
            p.add(actionLike);
            p.add(like);
            p.add(like);
            p.add(like);
        }
        if (from != null) {
            sb.append(" AND a.created_at >= ?");
            p.add(from.atStartOfDay(zone).toInstant());
        }
        if (to != null) {
            sb.append(" AND a.created_at < ?");
            p.add(to.plusDays(1).atStartOfDay(zone).toInstant());
        }
        return new Object[]{sb.toString(), p};
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
