package com.suam.dao;

import com.suam.config.Database;
import com.suam.exception.DataAccessException;
import com.suam.exception.ValidationException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Tiny JDBC helper so DAOs stay focused on SQL. Every value is bound as a parameter —
 * there is no way to splice user input into the SQL text through this class.
 */
public final class Jdbc {

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    private Jdbc() {
    }

    // ------------------------------------------------------------------ own connection

    public static <T> List<T> list(String sql, RowMapper<T> mapper, Object... params) {
        try (Connection c = Database.getConnection()) {
            return list(c, sql, mapper, params);
        } catch (SQLException e) {
            throw new DataAccessException("query failed: " + firstLine(sql), e);
        }
    }

    public static <T> Optional<T> one(String sql, RowMapper<T> mapper, Object... params) {
        List<T> rows = list(sql, mapper, params);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public static long count(String sql, Object... params) {
        return one(sql, rs -> rs.getLong(1), params).orElse(0L);
    }

    public static int update(String sql, Object... params) {
        try (Connection c = Database.getConnection()) {
            return update(c, sql, params);
        } catch (SQLException e) {
            throw translate(e, sql);
        }
    }

    public static long insert(String sql, Object... params) {
        try (Connection c = Database.getConnection()) {
            return insert(c, sql, params);
        } catch (SQLException e) {
            throw translate(e, sql);
        }
    }

    // ------------------------------------------------------------------ inside a transaction

    public static <T> List<T> list(Connection c, String sql, RowMapper<T> mapper, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(mapper.map(rs));
                }
                return out;
            }
        }
    }

    public static <T> Optional<T> one(Connection c, String sql, RowMapper<T> mapper, Object... params) throws SQLException {
        List<T> rows = list(c, sql, mapper, params);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public static int update(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    /** For INSERT … RETURNING id. */
    public static long insert(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    static void bind(PreparedStatement ps, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            int idx = i + 1;
            if (p == null) {
                ps.setNull(idx, Types.NULL);
            } else if (p instanceof Instant t) {
                ps.setTimestamp(idx, Timestamp.from(t));
            } else if (p instanceof LocalDate d) {
                ps.setObject(idx, d);
            } else if (p instanceof LocalDateTime d) {
                ps.setTimestamp(idx, Timestamp.valueOf(d));
            } else if (p instanceof BigDecimal b) {
                ps.setBigDecimal(idx, b);
            } else {
                ps.setObject(idx, p);
            }
        }
    }

    /** Nullable long column. */
    public static Long getLong(ResultSet rs, String col) throws SQLException {
        long v = rs.getLong(col);
        return rs.wasNull() ? null : v;
    }

    public static LocalDateTime localTime(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toLocalDateTime();
    }

    /** "%term%" for ILIKE, with LIKE wildcards in the term escaped. */
    public static String like(String term) {
        String t = term.strip().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + t + "%";
    }

    static RuntimeException translate(SQLException e, String sql) {
        if ("23505".equals(e.getSQLState())) {
            return new ValidationException("That value is already in use. Please choose another.");
        }
        if ("23514".equals(e.getSQLState())) {
            return new ValidationException("That change isn't allowed (it would break a data rule).");
        }
        return new DataAccessException("update failed: " + firstLine(sql), e);
    }

    private static String firstLine(String sql) {
        String s = sql.strip();
        int nl = s.indexOf('\n');
        return nl > 0 ? s.substring(0, nl) : s;
    }
}
