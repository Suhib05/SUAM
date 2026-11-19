package com.suam.model;

import java.time.OffsetDateTime;

/** A row of the users table. The password hash never leaves the service layer. */
public class User {

    private long id;
    private String fullName;
    private String email;
    private String passwordHash;
    private Role role;
    private boolean active;
    private int sessionVersion;
    private OffsetDateTime lastLoginAt;
    private boolean pending;
    private OffsetDateTime requestedAt;
    private OffsetDateTime createdAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public int getSessionVersion() { return sessionVersion; }
    public void setSessionVersion(int sessionVersion) { this.sessionVersion = sessionVersion; }

    public OffsetDateTime getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(OffsetDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; }

    public boolean isPending() { return pending; }
    public void setPending(boolean pending) { this.pending = pending; }

    public OffsetDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(OffsetDateTime requestedAt) { this.requestedAt = requestedAt; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    /** PENDING, ACTIVE or INACTIVE — for badges and filters. */
    public String getStatus() {
        return pending ? "PENDING" : active ? "ACTIVE" : "INACTIVE";
    }

    public String getInitials() {
        String[] parts = fullName == null ? new String[0] : fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty() && sb.length() < 2) sb.append(Character.toUpperCase(p.charAt(0)));
        }
        return sb.toString();
    }

    /** java.util.Date views for JSTL fmt:formatDate (null-safe). */
    public java.util.Date getLastLoginDate() { return lastLoginAt == null ? null : java.util.Date.from(lastLoginAt.toInstant()); }
    public java.util.Date getCreatedDate() { return createdAt == null ? null : java.util.Date.from(createdAt.toInstant()); }
    public java.util.Date getRequestedDate() { return requestedAt == null ? null : java.util.Date.from(requestedAt.toInstant()); }
}
