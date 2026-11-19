package com.suam.dto;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** One audit_logs row prepared for display. */
public class AuditEntry {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.US);

    private final long id;
    private final LocalDateTime at;
    private final String userName;
    private final Long userId;
    private final String action;
    private final String entityType;
    private final Long entityId;
    private final String details;
    private final String ip;

    public AuditEntry(long id, LocalDateTime at, Long userId, String userName, String action,
                      String entityType, Long entityId, String details, String ip) {
        this.id = id;
        this.at = at;
        this.userId = userId;
        this.userName = userName;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.details = details;
        this.ip = ip;
    }

    public long getId() { return id; }
    public String getWhen() { return at.format(FMT); }
    public Long getUserId() { return userId; }
    public String getUserName() { return userName; }
    public String getAction() { return action; }
    public String getEntityType() { return entityType; }
    public Long getEntityId() { return entityId; }
    public String getDetails() { return details; }
    public String getIp() { return ip; }

    /** "LOGIN_FAILED" → "Login failed" */
    public String getActionLabel() {
        String s = action.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Colour family for the badge: danger, warn, ok or neutral. */
    public String getTone() {
        if (action.contains("FAILED") || action.contains("DENIED") || action.contains("REJECTED")
                || action.contains("BLOCKED") || action.contains("CANCEL")) return "danger";
        if (action.contains("DEACTIVATED") || action.contains("RESET") || action.contains("PASSWORD")) return "warn";
        if (action.contains("SUCCESS") || action.contains("CREATED") || action.contains("APPROVED")) return "ok";
        return "neutral";
    }
}
