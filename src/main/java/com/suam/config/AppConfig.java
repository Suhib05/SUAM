package com.suam.config;

import java.time.ZoneId;

/**
 * Application settings, read from environment variables (or JVM system properties
 * with the same name) so that no credentials ever live in source control.
 *
 * <pre>
 *   SUAM_DB_URL       jdbc:postgresql://localhost:5432/suam_db
 *   SUAM_DB_USER      suam_app
 *   SUAM_DB_PASSWORD  (required, no default)
 *   SUAM_TIMEZONE     America/Toronto
 *   SUAM_CURRENCY     CAD
 *   SUAM_BCRYPT_COST  12
 *   SUAM_BASE_URL     http://localhost:8080/suam   (used in emailed links — never taken from the request)
 *   SUAM_SMTP_HOST    smtp.gmail.com               (optional; without it emails print to the console)
 *   SUAM_SMTP_PORT    587
 *   SUAM_SMTP_USER    you@gmail.com
 *   SUAM_SMTP_PASSWORD  (app password)
 *   SUAM_MAIL_FROM    SUAM &lt;you@gmail.com&gt;
 *   SUAM_SMTP_TLS     true  (false only for a local test inbox like Mailpit)
 * </pre>
 */
public final class AppConfig {

    private static final AppConfig INSTANCE = new AppConfig();

    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private final ZoneId zone;
    private final String currency;
    private final int bcryptCost;
    private final String baseUrl;
    private final String smtpHost;
    private final int smtpPort;
    private final String smtpUser;
    private final String smtpPassword;
    private final String mailFrom;
    private final boolean smtpTls;

    private AppConfig() {
        this.dbUrl = read("SUAM_DB_URL", "jdbc:postgresql://localhost:5432/suam_db");
        this.dbUser = read("SUAM_DB_USER", "suam_app");
        this.dbPassword = read("SUAM_DB_PASSWORD", null);
        this.zone = ZoneId.of(read("SUAM_TIMEZONE", "America/Toronto"));
        this.currency = read("SUAM_CURRENCY", "CAD");
        this.bcryptCost = Integer.parseInt(read("SUAM_BCRYPT_COST", "12"));
        String url = read("SUAM_BASE_URL", "http://localhost:8080/suam");
        this.baseUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        this.smtpHost = read("SUAM_SMTP_HOST", null);
        this.smtpPort = Integer.parseInt(read("SUAM_SMTP_PORT", "587"));
        this.smtpUser = read("SUAM_SMTP_USER", null);
        this.smtpPassword = read("SUAM_SMTP_PASSWORD", null);
        this.mailFrom = read("SUAM_MAIL_FROM", smtpUser == null ? "SUAM <no-reply@suam.local>" : smtpUser);
        this.smtpTls = !"false".equalsIgnoreCase(read("SUAM_SMTP_TLS", "true"));
    }

    public static AppConfig get() {
        return INSTANCE;
    }

    private static String read(String key, String fallback) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(key);
        }
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    public String dbUrl() { return dbUrl; }
    public String dbUser() { return dbUser; }
    public String dbPassword() { return dbPassword; }
    public ZoneId zone() { return zone; }
    public String currency() { return currency; }
    public int bcryptCost() { return bcryptCost; }
    public String baseUrl() { return baseUrl; }
    public String smtpHost() { return smtpHost; }
    public int smtpPort() { return smtpPort; }
    public String smtpUser() { return smtpUser; }
    public String smtpPassword() { return smtpPassword; }
    public String mailFrom() { return mailFrom; }
    public boolean mailConfigured() { return smtpHost != null; }
    /** STARTTLS on (default). Only turn off for a local test inbox such as Mailpit. */
    public boolean smtpTls() { return smtpTls; }
}
