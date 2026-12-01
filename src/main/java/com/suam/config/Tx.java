package com.suam.config;

import com.suam.exception.DataAccessException;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Runs a unit of work in one database transaction: commit on success, rollback on any failure.
 * Services use this for anything that writes to more than one table (e.g. product + opening stock).
 */
public final class Tx {

    @FunctionalInterface
    public interface Work<T> {
        T run(Connection c) throws SQLException;
    }

    private Tx() {
    }

    public static <T> T run(Work<T> work) {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException | Error e) {
                // Roll back on *anything*, including Errors: otherwise the finally block's
                // setAutoCommit(true) would commit the half-finished work (JDBC spec).
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Transaction failed", e);
        }
    }
}
