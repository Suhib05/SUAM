package com.suam.filter;

import com.suam.dao.ShellDao;
import com.suam.dto.SessionUser;
import com.suam.model.Role;
import com.suam.model.User;
import com.suam.service.AuthService;
import com.suam.support.FakeHttp;
import com.suam.support.FakeUsers;
import com.suam.util.LoginRateLimiter;
import com.suam.util.PasswordHasher;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Drives the real AuthenticationFilter + AuthService through realistic session scenarios:
 * role change (the bug this release fixes), password change (ST-020), deactivation, and
 * modified-ID access to admin-only records (ST-022).
 */
class SessionSecurityTest {

    private final FakeUsers users = new FakeUsers();
    private final AuthService auth = new AuthService(users, new FakeUsers.FakeAudit(),
            new PasswordHasher(PasswordHasher.MIN_COST), LoginRateLimiter.defaults());
    private final List<String> denied = new ArrayList<>();

    private final AuthenticationFilter filter = new AuthenticationFilter(new AuthenticationFilter.Gate() {
        @Override public boolean sessionStillValid(SessionUser u) { return auth.isSessionStillValid(u); }
        @Override public void accessDenied(SessionUser u, String path, String ip) { denied.add(u.getId() + " " + path); }
        @Override public ShellDao.Counts shellCounts() { return new ShellDao.Counts(0, 0); }
        @Override public String zoneId() { return "America/Toronto"; }
    });

    /** Simulates "signed in": the session holds the identity as it was at login. */
    private FakeHttp.Session signedIn(User u) {
        FakeHttp.Session s = new FakeHttp.Session();
        s.attributes.put(SessionUser.SESSION_KEY, SessionUser.from(u));
        return s;
    }

    private FakeHttp.Response hit(String method, String path, FakeHttp.Session s, FakeHttp.Chain chain) throws Exception {
        FakeHttp.Response res = new FakeHttp.Response();
        filter.doFilter(new FakeHttp.Request(method, path, s).proxy, res.proxy, chain);
        return res;
    }

    @Test
    void adminDemotedToStaffLosesAdminAccessOnTheVeryNextRequest() throws Exception {
        User suhib = users.add(1, "Suhib Amro", "suhib@example.com", Role.ADMIN, true);
        users.add(2, "Second Admin", "second@example.com", Role.ADMIN, true);
        FakeHttp.Session original = signedIn(suhib);

        FakeHttp.Chain before = new FakeHttp.Chain();
        hit("GET", "/users", original, before);
        assertTrue(before.called, "admin can open User Management");

        // Another admin changes Suhib's role (same rule as UserDao.updateDetails SQL).
        users.updateDetails(1, "Suhib Amro", "suhib@example.com", Role.STAFF);

        FakeHttp.Chain after = new FakeHttp.Chain();
        FakeHttp.Response res = hit("GET", "/users", original, after);
        assertFalse(after.called, "old session must not reach an admin page");
        assertEquals(302, res.status);
        assertEquals("/suam/login?expired", res.redirect);
        assertTrue(original.invalidated, "old session is destroyed, not just refused");
    }

    @Test
    void roleMismatchAloneInvalidatesEvenIfVersionWasNotBumped() throws Exception {
        User u = users.add(1, "Suhib Amro", "suhib@example.com", Role.ADMIN, true);
        FakeHttp.Session s = signedIn(u);
        u.setRole(Role.STAFF);                      // e.g. changed directly in the database
        FakeHttp.Chain chain = new FakeHttp.Chain();
        assertEquals("/suam/login?expired", hit("GET", "/dashboard", s, chain).redirect);
        assertFalse(chain.called);
    }

    @Test
    void st020_passwordChangeEndsEveryOtherSession() throws Exception {
        User u = users.add(1, "Suhib Amro", "suhib@example.com", Role.ADMIN, true);
        FakeHttp.Session laptop = signedIn(u);
        FakeHttp.Session phone = signedIn(u);

        int newVersion = users.updatePassword(1, "$2a$10$new");
        // The session that changed the password is re-issued with the new version (SettingsServlet).
        laptop.attributes.put(SessionUser.SESSION_KEY, new SessionUser(1, "Suhib Amro", "suhib@example.com", Role.ADMIN, newVersion));

        FakeHttp.Chain phoneChain = new FakeHttp.Chain();
        assertEquals("/suam/login?expired", hit("GET", "/dashboard", phone, phoneChain).redirect);
        assertFalse(phoneChain.called);

        FakeHttp.Chain laptopChain = new FakeHttp.Chain();
        hit("GET", "/dashboard", laptop, laptopChain);
        assertTrue(laptopChain.called, "the device that changed the password stays signed in");
    }

    @Test
    void deactivatedAccountIsSignedOutEverywhere() throws Exception {
        User u = users.add(3, "Staff Member", "staff@example.com", Role.STAFF, true);
        FakeHttp.Session s = signedIn(u);
        users.setActive(3, false);
        FakeHttp.Chain chain = new FakeHttp.Chain();
        assertEquals("/suam/login?expired", hit("GET", "/sales/new", s, chain).redirect);
        assertFalse(chain.called);
        assertTrue(s.invalidated);
    }

    @Test
    void deletedOrUnknownAccountIsSignedOut() throws Exception {
        FakeHttp.Session s = new FakeHttp.Session();
        s.attributes.put(SessionUser.SESSION_KEY, new SessionUser(99, "Ghost", "ghost@example.com", Role.ADMIN, 0));
        assertEquals("/suam/login?expired", hit("GET", "/dashboard", s, new FakeHttp.Chain()).redirect);
    }

    @Test
    void st022_staffCannotReachAnotherUsersRecordByChangingTheId() throws Exception {
        users.add(1, "Suhib Amro", "suhib@example.com", Role.ADMIN, true);
        User staff = users.add(3, "Staff Member", "staff@example.com", Role.STAFF, true);
        FakeHttp.Session s = signedIn(staff);

        for (String[] attempt : new String[][]{{"GET", "/users/1"}, {"POST", "/users/1"}, {"POST", "/users/1/deactivate"},
                {"GET", "/audit"}, {"GET", "/reports/sales.csv"}, {"POST", "/inventory/adjust"}}) {
            FakeHttp.Chain chain = new FakeHttp.Chain();
            FakeHttp.Response res = hit(attempt[0], attempt[1], s, chain);
            assertEquals(403, res.status, attempt[0] + " " + attempt[1]);
            assertFalse(chain.called, attempt[0] + " " + attempt[1]);
        }
        assertEquals(6, denied.size(), "every attempt is audited");
        assertTrue(denied.get(0).startsWith("3 /users/1"));
    }

    @Test
    void anonymousRequestsGoToLoginButPublicPagesStayOpen() throws Exception {
        FakeHttp.Chain chain = new FakeHttp.Chain();
        assertEquals("/suam/login", hit("GET", "/dashboard", null, chain).redirect);
        assertFalse(chain.called);
        for (String open : new String[]{"/login", "/forgot-password", "/register", "/assets/css/suam.css"}) {
            FakeHttp.Chain c = new FakeHttp.Chain();
            hit("GET", open, null, c);
            assertTrue(c.called, open);
        }
    }
}
