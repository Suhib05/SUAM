package com.suam.service;

import com.suam.config.AppConfig;
import com.suam.dao.AuditLogDao;
import com.suam.dao.UserDao;
import com.suam.dto.AuditEntry;
import com.suam.dto.SessionUser;
import com.suam.exception.ForbiddenException;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.model.Role;
import com.suam.model.User;
import com.suam.util.Mailer;
import com.suam.util.PasswordHasher;
import com.suam.util.Tokens;
import com.suam.util.Validator;

import java.time.ZoneId;
import java.util.List;
import java.util.Map;

/** User Management (FR-003): Admin-only. Every method re-checks the caller's role. */
public class UserAdminService {

    private final UserDao users;
    private final AuditLogDao audit;
    private final AccountService accounts;
    private final PasswordHasher hasher;
    private final Mailer mailer;
    private final AppConfig config;
    private final ZoneId zone;

    public UserAdminService(UserDao users, AuditLogDao audit, AccountService accounts, PasswordHasher hasher,
                            Mailer mailer, AppConfig config) {
        this.users = users;
        this.audit = audit;
        this.accounts = accounts;
        this.hasher = hasher;
        this.mailer = mailer;
        this.config = config;
        this.zone = config.zone();
    }

    public List<User> list(SessionUser admin, String status, String q) {
        requireAdmin(admin);
        return users.list(normaliseStatus(status), q);
    }

    public Map<String, Long> counts(SessionUser admin) {
        requireAdmin(admin);
        return users.statusCounts();
    }

    public User get(SessionUser admin, long id) {
        requireAdmin(admin);
        return find(id);
    }

    public List<AuditEntry> activity(SessionUser admin, long id) {
        requireAdmin(admin);
        return audit.recent(id, zone, 10);
    }

    public void approve(SessionUser admin, long id, String roleRaw, String ip) {
        requireAdmin(admin);
        User u = find(id);
        Role role = parseRole(roleRaw);
        if (!users.approve(id, role, admin.getId())) {
            throw new ValidationException("This request was already handled.");
        }
        audit.log(admin.getId(), "ACCESS_APPROVED", "USER", id, u.getEmail() + " as " + role, ip);
        mailer.send(u.getEmail(), "Your SUAM account is ready",
                "Hi " + u.getFullName() + ",\n\nYour request was approved. You can now sign in as "
                        + role.getLabel() + ":\n" + config.baseUrl() + "/login\n");
    }

    public void reject(SessionUser admin, long id, String ip) {
        requireAdmin(admin);
        User u = find(id);
        if (!users.reject(id)) {
            throw new ValidationException("This request was already handled.");
        }
        audit.log(admin.getId(), "ACCESS_REJECTED", "USER", id, u.getEmail(), ip);
    }

    /**
     * Admin adds someone directly. The Admin never knows the password: the account gets a
     * random one and the person receives a "set your password" link.
     */
    public long create(SessionUser admin, String fullName, String email, String roleRaw, String ip) {
        requireAdmin(admin);
        String name = Validator.requireText(fullName, "Full name", 120);
        String mail = Validator.requireEmail(email);
        Role role = parseRole(roleRaw);
        if (users.findByEmail(mail).isPresent()) {
            throw new ValidationException("An account with this email already exists.");
        }
        long id = users.insertActive(name, mail, hasher.hash(Tokens.newToken()), role);
        audit.log(admin.getId(), "USER_CREATED", "USER", id, mail + " as " + role, ip);
        accounts.sendResetLink(find(id), ip, "You've been invited to SUAM",
                "Hi " + name + ",\n\n" + admin.getFullName() + " created a SUAM account for you (" + role.getLabel()
                        + ").\nSet your password with this link (valid for " + AccountService.RESET_TTL.toMinutes()
                        + " minutes):\n\n%s\n");
        return id;
    }

    public void update(SessionUser admin, long id, String fullName, String email, String roleRaw, String ip) {
        requireAdmin(admin);
        User u = find(id);
        if (u.isPending()) {
            throw new ValidationException("Approve or reject this request first.");
        }
        String name = Validator.requireText(fullName, "Full name", 120);
        String mail = Validator.requireEmail(email);
        Role role = parseRole(roleRaw);
        if (u.getRole() == Role.ADMIN && role != Role.ADMIN && u.isActive() && users.countActiveAdmins() <= 1) {
            throw new ValidationException("SUAM needs at least one active Admin. Promote someone else first.");
        }
        users.findByEmail(mail).filter(o -> o.getId() != id).ifPresent(o -> {
            throw new ValidationException("An account with this email already exists.");
        });
        users.updateDetails(id, name, mail, role);
        audit.log(admin.getId(), "USER_UPDATED", "USER", id,
                u.getRole() != role ? "role " + u.getRole() + "→" + role : "details", ip);
    }

    public void setActive(SessionUser admin, long id, boolean active, String ip) {
        requireAdmin(admin);
        User u = find(id);
        if (!active && id == admin.getId()) {
            throw new ValidationException("You can't deactivate your own account.");
        }
        if (!active && u.getRole() == Role.ADMIN && u.isActive() && users.countActiveAdmins() <= 1) {
            throw new ValidationException("SUAM needs at least one active Admin.");
        }
        if (users.setActive(id, active)) {
            audit.log(admin.getId(), active ? "USER_REACTIVATED" : "USER_DEACTIVATED", "USER", id, u.getEmail(), ip);
        }
    }

    public void sendReset(SessionUser admin, long id, String ip) {
        requireAdmin(admin);
        User u = find(id);
        if (!u.isActive()) {
            throw new ValidationException("Reactivate the account before sending a reset link.");
        }
        accounts.sendResetLink(u, ip, "Reset your SUAM password",
                "Hi " + u.getFullName() + ",\n\nAn administrator sent you a link to set a new SUAM password.\n"
                        + "It works once and expires in " + AccountService.RESET_TTL.toMinutes() + " minutes:\n\n%s\n");
        audit.log(admin.getId(), "PASSWORD_RESET_SENT", "USER", id, u.getEmail(), ip);
    }

    // ------------------------------------------------------------------ helpers

    private User find(long id) {
        return users.findById(id)
                .filter(u -> !u.getEmail().endsWith("@suam.local"))
                .orElseThrow(() -> new NotFoundException("User " + id));
    }

    static Role parseRole(String raw) {
        if ("ADMIN".equals(raw)) return Role.ADMIN;
        if ("STAFF".equals(raw)) return Role.STAFF;
        throw new ValidationException("Choose Admin or Staff.");
    }

    static String normaliseStatus(String s) {
        return s != null && List.of("pending", "active", "inactive", "all").contains(s) ? s : "active";
    }

    private static void requireAdmin(SessionUser u) {
        if (u == null || !u.isAdmin()) {
            throw new ForbiddenException("Administrator role required");
        }
    }
}
