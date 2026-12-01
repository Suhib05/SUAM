package com.suam.config;

import com.suam.exception.DataAccessException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Owns the JDBC connection pool. Started and stopped by {@link AppLifecycleListener}.
 */
public final class Database {

    private static volatile HikariDataSource dataSource;

    private Database() {
    }

    static synchronized void start(AppConfig config) {
        if (dataSource != null) {
            return;
        }
        if (config.dbPassword() == null) {
            throw new IllegalStateException(
                    "SUAM_DB_PASSWORD is not set. See README → 'Configure environment variables'.");
        }
        HikariConfig hc = new HikariConfig();
        hc.setPoolName("suam-pool");
        hc.setJdbcUrl(config.dbUrl());
        hc.setDriverClassName("org.postgresql.Driver");   // Tomcat webapp classloader: don't rely on DriverManager lookup
        hc.setUsername(config.dbUser());
        hc.setPassword(config.dbPassword());
        hc.setMaximumPoolSize(10);
        hc.setMinimumIdle(2);
        hc.setAutoCommit(true);
        hc.setConnectionTimeout(10_000);
        dataSource = new HikariDataSource(hc);
    }

    /** Starts the pool from the environment (SUAM_DB_*). Used by integration tests. */
    public static synchronized void startFromEnvironment() {
        start(AppConfig.get());
    }

    static synchronized void stop() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }

    public static Connection getConnection() {
        HikariDataSource ds = dataSource;
        if (ds == null) {
            throw new DataAccessException("Database pool is not started", null);
        }
        try {
            return ds.getConnection();
        } catch (SQLException e) {
            throw new DataAccessException("Could not obtain a database connection", e);
        }
    }
}
