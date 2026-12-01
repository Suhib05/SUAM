package com.suam.service;

import com.suam.dao.AuditLogDao;
import com.suam.dao.UserDao;
import com.suam.dto.SessionUser;
import com.suam.exception.ValidationException;
import com.suam.model.User;
import com.suam.util.LoginRateLimiter;
import com.suam.util.PasswordHasher;
import com.suam.util.Validator;

import java.util.Optional;

/** Login, first-run administrator setup and session validity rules. */
public class AuthService {

    /** The only message a failed login ever shows, so attackers can't probe which emails exist. */
    public static final String GENERIC_FAILURE = "Incorrect email or password.";
    public static final String LOCKED_MESSAGE =
            "Too many failed sign-in attempts. Please wait 15 minutes and try again.";

    public static final String PENDING_MESSAGE =
            "Your account request is waiting for an administrator to approve it.";

    public enum Outcome { SUCCESS, INVALID, LOCKED, PENDING }

    public record LoginResult(Outcome outcome, SessionUser user) {
        static LoginResult invalid() { return new LoginResult(Outcome.INVALID, null); }
        static LoginResult locked() { return new LoginResult(Outcome.LOCKED, null); }
    }

    private final UserDao users;
    private final AuditLogDao audit;
    private final PasswordHasher hasher;
    private final LoginRateLimiter limiter;

    public AuthService(UserDao users, AuditLogDao audit, PasswordHasher hasher, LoginRateLimiter limiter) {
        this.users = users;
        this.audit = audit;
        this.hasher = hasher;
        this.limiter = limiter;
    }

    public LoginResult login(String rawEmail, String password, String ip) {
        String email = rawEmail == null ? "" : rawEmail.strip().toLowerCase();

        if (limiter.isBlocked(email, ip)) {
            audit.log(null, "LOGIN_BLOCKED", "USER", null, "Rate limit active for " + mask(email), ip);
            return LoginResult.locked();
        }

        Optional<User> found = email.isEmpty() || email.length() > 254 ? Optional.empty() : users.findByEmail(email);
        if (found.isEmpty()) {
            hasher.simulateCheck(password);
            limiter.recordFailure(email, ip);
            audit.log(null, "LOGIN_FAILED", "USER", null, "Unknown account " + mask(email), ip);
            return LoginResult.invalid();
        }

        User user = found.get();
        boolean passwordOk = hasher.matches(password, user.getPasswordHash());
        if (passwordOk && user.isPending()) {
            // Only revealed to someone who knows the password, so it leaks nothing.
            return new LoginResult(Outcome.PENDING, null);
        }
        if (!passwordOk || !user.isActive()) {
            limiter.recordFailure(email, ip);
            audit.log(user.getId(), "LOGIN_FAILED", "USER", user.getId(),
                    user.isActive() ? "Wrong password" : "Inactive account", ip);
            return LoginResult.invalid();
        }

        limiter.recordSuccess(email);
        users.touchLastLogin(user.getId());
        audit.log(user.getId(), "LOGIN_SUCCESS", "USER", user.getId(), null, ip);
        return new LoginResult(Outcome.SUCCESS, SessionUser.from(user));
    }

    public void logout(SessionUser user, String ip) {
        if (user != null) {
            audit.log(user.getId(), "LOGOUT", "USER", user.getId(), null, ip);
        }
    }

    /** True while no active administrator exists — the only time /setup is reachable. */
    public boolean isSetupRequired() {
        return !users.activeAdminExists();
    }

    public long createInitialAdmin(String fullName, String email, String password, String confirm, String ip) {
        String name = Validator.requireText(fullName, "Full name", 120);
        String mail = Validator.requireEmail(email);
        Validator.requireNewPassword(password, confirm);

        if (users.findByEmail(mail).isPresent()) {
            throw new ValidationException("An account with this email already exists.");
        }
        long id = users.insertInitialAdmin(name, mail, hasher.hash(password))
                .orElseThrow(() -> new ValidationException("Setup has already been completed."));
        audit.log(id, "INITIAL_ADMIN_CREATED", "USER", id, null, ip);
        return id;
    }

    /**
     * A session stays valid only while the account is active, its session_version hasn't
     * changed (password change, role change, deactivation) and — as a second, independent
     * guard — the role stored in the session still matches the database.
     */
    public boolean isSessionStillValid(SessionUser su) {
        if (su == null) {
            return false;
        }
        return users.findSessionState(su.getId())
                .map(s -> s.active() && s.sessionVersion() == su.getSessionVersion() && s.role() == su.getRole())
                .orElse(false);
    }

    /** "layla@example.com" → "la***@example.com" so audit rows don't collect full typed emails. */
    static String mask(String email) {
        if (email == null || email.isEmpty()) {
            return "(blank)";
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return email.length() <= 2 ? "***" : email.substring(0, 2) + "***";
        }
        String local = email.substring(0, at);
        String shown = local.length() <= 2 ? local.substring(0, 1) : local.substring(0, 2);
        return shown + "***" + email.substring(at);
    }
}
