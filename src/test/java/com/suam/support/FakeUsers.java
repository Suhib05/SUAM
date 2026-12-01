package com.suam.support;

import com.suam.dao.AuditLogDao;
import com.suam.dao.UserDao;
import com.suam.model.Role;
import com.suam.model.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory stand-in for the users table. Its update rules mirror the SQL in UserDao
 * (role change / password change / deactivation bump session_version); the SQL itself is
 * exercised against PostgreSQL by the integration tests in com.suam.it.
 */
public class FakeUsers extends UserDao {

    public final Map<Long, User> rows = new HashMap<>();
    public final List<String> calls = new ArrayList<>();

    public User add(long id, String name, String email, Role role, boolean active) {
        User u = new User();
        u.setId(id);
        u.setFullName(name);
        u.setEmail(email);
        u.setRole(role);
        u.setActive(active);
        u.setPasswordHash("$2a$10$fakehashfakehashfakehashfakehashfakehashfakehashfake");
        rows.put(id, u);
        return u;
    }

    @Override
    public Optional<SessionState> findSessionState(long id) {
        User u = rows.get(id);
        return u == null ? Optional.empty() : Optional.of(new SessionState(u.isActive(), u.getSessionVersion(), u.getRole()));
    }

    @Override
    public Optional<User> findById(long id) {
        return Optional.ofNullable(rows.get(id));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return rows.values().stream().filter(u -> u.getEmail().equals(email)).findFirst();
    }

    @Override
    public void updateDetails(long id, String fullName, String email, Role role) {
        calls.add("updateDetails " + id + " " + role);
        User u = rows.get(id);
        if (u.getRole() != role) u.setSessionVersion(u.getSessionVersion() + 1);
        u.setFullName(fullName);
        u.setEmail(email);
        u.setRole(role);
    }

    @Override
    public void updateProfile(long id, String fullName, String email) {
        calls.add("updateProfile " + id);
        rows.get(id).setFullName(fullName);
        rows.get(id).setEmail(email);
    }

    @Override
    public int updatePassword(long id, String newHash) {
        User u = rows.get(id);
        u.setPasswordHash(newHash);
        u.setSessionVersion(u.getSessionVersion() + 1);
        return u.getSessionVersion();
    }

    @Override
    public boolean setActive(long id, boolean active) {
        User u = rows.get(id);
        if (u.isActive() == active) return false;
        u.setActive(active);
        if (!active) u.setSessionVersion(u.getSessionVersion() + 1);
        return true;
    }

    @Override
    public long countActiveAdmins() {
        return rows.values().stream().filter(u -> u.isActive() && u.getRole() == Role.ADMIN).count();
    }

    @Override
    public void touchLastLogin(long id) {
    }

    /** Audit sink that records instead of writing to the database. */
    public static class FakeAudit extends AuditLogDao {
        public final List<String> actions = new ArrayList<>();

        @Override
        public void log(Long userId, String action, String entityType, Long entityId, String details, String ip) {
            actions.add(action);
        }
    }
}
