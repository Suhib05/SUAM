package com.suam.service;

import com.suam.config.AppConfig;
import com.suam.dao.AuditLogDao;
import com.suam.dao.PasswordResetDao;
import com.suam.dao.UserDao;
import com.suam.dto.SessionUser;
import com.suam.exception.ValidationException;
import com.suam.model.User;
import com.suam.util.Mailer;
import com.suam.util.PasswordHasher;
import com.suam.util.RateLimiter;
import com.suam.util.Tokens;
import com.suam.util.Validator;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Self-service account flows: request access, forgot / reset password, and a signed-in
 * user's own profile and password.
 */
public class AccountService {

    public static final Duration RESET_TTL = Duration.ofMinutes(30);
    public static final String RATE_LIMITED = "Too many requests from this device. Please try again in 15 minutes.";

    private final UserDao users;
    private final PasswordResetDao resets;
    private final AuditLogDao audit;
    private final PasswordHasher hasher;
    private final Mailer mailer;
    private final AppConfig config;

    private final RateLimiter requestsPerIp = new RateLimiter(5, Duration.ofMinutes(15));
    private final RateLimiter resetsPerIp = new RateLimiter(5, Duration.ofMinutes(15));
    private final RateLimiter resetsPerEmail = new RateLimiter(3, Duration.ofMinutes(15));

    public AccountService(UserDao users, PasswordResetDao resets, AuditLogDao audit, PasswordHasher hasher,
                          Mailer mailer, AppConfig config) {
        this.users = users;
        this.resets = resets;
        this.audit = audit;
        this.hasher = hasher;
        this.mailer = mailer;
        this.config = config;
    }

    // ------------------------------------------------------------------ request access

    /**
     * Creates a pending account. The response is identical whether or not the email is
     * already registered, so the form can't be used to discover who has an account.
     */
    public void requestAccess(String fullName, String email, String password, String confirm, String ip) {
        String name = Validator.requireText(fullName, "Full name", 120);
        String mail = Validator.requireEmail(email);
        Validator.requireNewPassword(password, confirm);
        if (!requestsPerIp.tryAcquire(ip)) {
            throw new ValidationException(RATE_LIMITED);
        }
        if (users.findByEmail(mail).isPresent()) {
            audit.log(null, "ACCESS_REQUEST_DUPLICATE", "USER", null, null, ip);
            return;
        }
        long id = users.insertPending(name, mail, hasher.hash(password));
        audit.log(id, "ACCESS_REQUESTED", "USER", id, name, ip);

        String link = config.baseUrl() + "/users?status=pending";
        for (String admin : users.activeAdminEmails()) {
            mailer.send(admin, "SUAM: new account request from " + name,
                    name + " (" + mail + ") asked for access to SUAM.\n\n"
                            + "Review the request and choose Admin or Staff:\n" + link + "\n");
        }
    }

    // ------------------------------------------------------------------ forgot / reset

    /** Always "succeeds" from the caller's point of view; only real, active accounts get an email. */
    public void forgotPassword(String email, String ip) {
        String mail = email == null ? "" : email.strip().toLowerCase();
        if (!resetsPerIp.tryAcquire(ip)) {
            throw new ValidationException(RATE_LIMITED);
        }
        if (mail.isEmpty() || mail.length() > 254 || !resetsPerEmail.tryAcquire(mail)) {
            return;
        }
        Optional<User> found = users.findByEmail(mail).filter(User::isActive);
        if (found.isEmpty()) {
            audit.log(null, "PASSWORD_RESET_UNKNOWN", "USER", null, null, ip);
            return;
        }
        User u = found.get();
        sendResetLink(u, ip, "Reset your SUAM password",
                "Hi " + u.getFullName() + ",\n\nSomeone (hopefully you) asked to reset your SUAM password.\n"
                        + "This link works once and expires in " + RESET_TTL.toMinutes() + " minutes:\n\n%s\n\n"
                        + "If you didn't ask for this, you can ignore this email — your password won't change.\n");
        audit.log(u.getId(), "PASSWORD_RESET_REQUESTED", "USER", u.getId(), null, ip);
    }

    /** Used by forgot-password and by Admins ("send reset link", new accounts). */
    void sendResetLink(User u, String ip, String subject, String bodyTemplate) {
        String token = Tokens.newToken();
        resets.issue(u.getId(), Tokens.sha256Hex(token), Instant.now().plus(RESET_TTL), ip);
        String link = config.baseUrl() + "/reset-password?token=" + token;
        mailer.send(u.getEmail(), subject, String.format(bodyTemplate, link));
    }

    public boolean isResetTokenValid(String token) {
        return Tokens.looksValid(token) && resets.findValidUser(Tokens.sha256Hex(token)).isPresent();
    }

    public void resetPassword(String token, String password, String confirm, String ip) {
        Validator.requireNewPassword(password, confirm);
        if (!Tokens.looksValid(token)) {
            throw new ValidationException("This reset link is invalid or has expired.");
        }
        long userId = resets.consume(Tokens.sha256Hex(token))
                .orElseThrow(() -> new ValidationException("This reset link is invalid or has expired."));
        users.updatePassword(userId, hasher.hash(password));   // also signs out every session
        audit.log(userId, "PASSWORD_RESET_COMPLETED", "USER", userId, null, ip);
    }

    // ------------------------------------------------------------------ own profile

    public User me(SessionUser su) {
        return users.findById(su.getId()).orElseThrow(() -> new IllegalStateException("Signed-in user vanished"));
    }

    /** @return the refreshed session identity (name/email may have changed) */
    public SessionUser updateProfile(SessionUser su, String fullName, String email, String ip) {
        String name = Validator.requireText(fullName, "Full name", 120);
        String mail = Validator.requireEmail(email);
        Optional<User> other = users.findByEmail(mail);
        if (other.isPresent() && other.get().getId() != su.getId()) {
            throw new ValidationException("An account with this email already exists.");
        }
        users.updateProfile(su.getId(), name, mail);
        audit.log(su.getId(), "PROFILE_UPDATED", "USER", su.getId(), null, ip);
        return new SessionUser(su.getId(), name, mail, su.getRole(), su.getSessionVersion());
    }

    /**
     * Changes the password after checking the current one. Every OTHER session is signed out
     * (session_version bump); the returned identity keeps this session signed in.
     */
    public SessionUser changePassword(SessionUser su, String current, String password, String confirm, String ip) {
        User u = me(su);
        if (!hasher.matches(current, u.getPasswordHash())) {
            audit.log(su.getId(), "PASSWORD_CHANGE_FAILED", "USER", su.getId(), "Wrong current password", ip);
            throw new ValidationException("Your current password is incorrect.");
        }
        Validator.requireNewPassword(password, confirm);
        if (hasher.matches(password, u.getPasswordHash())) {
            throw new ValidationException("Choose a password you haven't used for this account.");
        }
        int version = users.updatePassword(su.getId(), hasher.hash(password));
        audit.log(su.getId(), "PASSWORD_CHANGED", "USER", su.getId(), null, ip);
        return new SessionUser(su.getId(), su.getFullName(), su.getEmail(), su.getRole(), version);
    }
}
