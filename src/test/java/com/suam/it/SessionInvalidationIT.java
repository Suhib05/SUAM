package com.suam.it;

import com.suam.config.Services;
import com.suam.dto.SessionUser;
import com.suam.model.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The release's headline fix, against the real users table and SQL (plus ST-020). */
class SessionInvalidationIT extends DatabaseIT {

    @Test
    void roleChangeInvalidatesTheOldSessionAndANewLoginGetsTheNewRole() {
        SessionUser actingAdmin = newUser(Role.ADMIN);
        SessionUser target = newUser(Role.ADMIN, "target-password-1");
        assertTrue(Services.auth().isSessionStillValid(target));

        Services.userAdmin().update(actingAdmin, target.getId(), target.getFullName(), target.getEmail(), "STAFF", IP);

        assertFalse(Services.auth().isSessionStillValid(target), "old ADMIN session must be rejected");
        SessionUser fresh = Services.auth().login(target.getEmail(), "target-password-1", IP).user();
        assertEquals(Role.STAFF, fresh.getRole());
        assertTrue(Services.auth().isSessionStillValid(fresh));
    }

    @Test
    void sameRoleEditKeepsSessions() {
        SessionUser admin = newUser(Role.ADMIN);
        SessionUser staff = newUser(Role.STAFF);
        Services.userAdmin().update(admin, staff.getId(), "Renamed Staff", staff.getEmail(), "STAFF", IP);
        assertTrue(Services.auth().isSessionStillValid(staff));
    }

    @Test
    void st020_passwordChangeEndsOtherSessionsButKeepsThisOne() {
        SessionUser laptop = newUser(Role.STAFF, "old-password-123");
        SessionUser phone = Services.auth().login(laptop.getEmail(), "old-password-123", IP).user();

        SessionUser updated = Services.accounts().changePassword(laptop, "old-password-123", "new-password-456",
                "new-password-456", IP);

        assertFalse(Services.auth().isSessionStillValid(phone));
        assertFalse(Services.auth().isSessionStillValid(laptop));
        assertTrue(Services.auth().isSessionStillValid(updated));
        assertNull(Services.auth().login(laptop.getEmail(), "old-password-123", IP).user(), "old password no longer works");
    }

    @Test
    void deactivationEndsEverySession() {
        SessionUser admin = newUser(Role.ADMIN);
        SessionUser staff = newUser(Role.STAFF);
        Services.userAdmin().setActive(admin, staff.getId(), false, IP);
        assertFalse(Services.auth().isSessionStillValid(staff));
    }
}
