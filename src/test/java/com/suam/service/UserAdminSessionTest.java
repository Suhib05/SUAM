package com.suam.service;

import com.suam.config.AppConfig;
import com.suam.dao.PasswordResetDao;
import com.suam.dto.SessionUser;
import com.suam.exception.ValidationException;
import com.suam.model.Role;
import com.suam.support.FakeUsers;
import com.suam.util.Mailer;
import com.suam.util.PasswordHasher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Role changes made through User Management must invalidate the target's sessions. */
class UserAdminSessionTest {

    private final FakeUsers users = new FakeUsers();
    private final FakeUsers.FakeAudit audit = new FakeUsers.FakeAudit();
    private final PasswordHasher hasher = new PasswordHasher(PasswordHasher.MIN_COST);
    private final Mailer mailer = new Mailer(AppConfig.get());
    private final AccountService accounts = new AccountService(users, new PasswordResetDao(), audit, hasher, mailer, AppConfig.get());
    private final UserAdminService service = new UserAdminService(users, audit, accounts, hasher, mailer, AppConfig.get());
    private final AuthService auth = new AuthService(users, audit, hasher, com.suam.util.LoginRateLimiter.defaults());

    @Test
    void changingRoleInvalidatesTheTargetsExistingSession() {
        users.add(1, "Suhib Amro", "suhib@example.com", Role.ADMIN, true);
        users.add(2, "Second Admin", "second@example.com", Role.ADMIN, true);
        SessionUser suhibsOldSession = SessionUser.from(users.rows.get(1L));
        SessionUser actingAdmin = SessionUser.from(users.rows.get(2L));
        assertTrue(auth.isSessionStillValid(suhibsOldSession));

        service.update(actingAdmin, 1, "Suhib Amro", "suhib@example.com", "STAFF", "127.0.0.1");

        assertEquals(Role.STAFF, users.rows.get(1L).getRole());
        assertFalse(auth.isSessionStillValid(suhibsOldSession));
        assertTrue(audit.actions.contains("USER_UPDATED"));
    }

    @Test
    void editingNameOnlyKeepsSessionsAlive() {
        users.add(1, "Suhib Amro", "suhib@example.com", Role.STAFF, true);
        users.add(2, "Second Admin", "second@example.com", Role.ADMIN, true);
        SessionUser s = SessionUser.from(users.rows.get(1L));
        service.update(SessionUser.from(users.rows.get(2L)), 1, "Suhib M. Amro", "suhib@example.com", "STAFF", "127.0.0.1");
        assertTrue(auth.isSessionStillValid(s));
    }

    @Test
    void lastActiveAdminCannotBeDemotedOrDeactivated() {
        users.add(1, "Only Admin", "admin@example.com", Role.ADMIN, true);
        SessionUser admin = SessionUser.from(users.rows.get(1L));
        assertThrows(ValidationException.class, () -> service.update(admin, 1, "Only Admin", "admin@example.com", "STAFF", "ip"));
        assertThrows(ValidationException.class, () -> service.setActive(admin, 1, false, "ip"));
        assertEquals(Role.ADMIN, users.rows.get(1L).getRole());
    }

    @Test
    void staffCannotCallAdminOperationsEvenIfTheyBypassTheFilter() {
        users.add(1, "Suhib Amro", "suhib@example.com", Role.ADMIN, true);
        users.add(3, "Staff", "staff@example.com", Role.STAFF, true);
        SessionUser staff = SessionUser.from(users.rows.get(3L));
        assertThrows(com.suam.exception.ForbiddenException.class,
                () -> service.update(staff, 3, "Staff", "staff@example.com", "ADMIN", "ip"), "no self-promotion");
        assertThrows(com.suam.exception.ForbiddenException.class, () -> service.get(staff, 1));
        assertEquals(Role.STAFF, users.rows.get(3L).getRole());
    }

    @Test
    void profileUpdatesOnlyEverTouchTheSignedInUser() {
        users.add(1, "Suhib Amro", "suhib@example.com", Role.ADMIN, true);
        users.add(3, "Staff", "staff@example.com", Role.STAFF, true);
        SessionUser staff = SessionUser.from(users.rows.get(3L));
        accounts.updateProfile(staff, "Renamed", "staff@example.com", "ip");
        assertEquals("[updateProfile 3]", users.calls.toString());
        assertEquals("Suhib Amro", users.rows.get(1L).getFullName());
    }
}
