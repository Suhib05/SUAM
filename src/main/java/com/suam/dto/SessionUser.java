package com.suam.dto;

import com.suam.model.Role;
import com.suam.model.User;

import java.io.Serial;
import java.io.Serializable;

/**
 * The minimal, immutable identity kept in the HTTP session after login.
 * Holds no password material.
 */
public final class SessionUser implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String SESSION_KEY = "suam.user";

    private final long id;
    private final String fullName;
    private final String email;
    private final Role role;
    private final int sessionVersion;

    public SessionUser(long id, String fullName, String email, Role role, int sessionVersion) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.sessionVersion = sessionVersion;
    }

    public static SessionUser from(User u) {
        return new SessionUser(u.getId(), u.getFullName(), u.getEmail(), u.getRole(), u.getSessionVersion());
    }

    public long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public int getSessionVersion() { return sessionVersion; }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public String getFirstName() {
        int space = fullName.indexOf(' ');
        return space > 0 ? fullName.substring(0, space) : fullName;
    }

    public String getInitials() {
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(p.charAt(0)));
            }
        }
        return sb.toString();
    }
}
