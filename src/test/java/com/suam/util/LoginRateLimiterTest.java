package com.suam.util;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

/** ST-011: repeated failures block the account, even for the correct password, until the window passes. */
class LoginRateLimiterTest {

    private static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-11-18T12:00:00Z");
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void blocksAccountAfterFiveFailuresAndReleasesAfterWindow() {
        MutableClock clock = new MutableClock();
        LoginRateLimiter limiter = new LoginRateLimiter(5, 20, Duration.ofMinutes(15), clock);

        for (int i = 0; i < 4; i++) limiter.recordFailure("a@x.com", "1.1.1.1");
        assertFalse(limiter.isBlocked("a@x.com", "1.1.1.1"));
        limiter.recordFailure("A@X.com ", "1.1.1.1");          // case/space-insensitive
        assertTrue(limiter.isBlocked("a@x.com", "9.9.9.9"));    // blocked from any IP

        clock.now = clock.now.plus(Duration.ofMinutes(16));
        assertFalse(limiter.isBlocked("a@x.com", "1.1.1.1"));
    }

    @Test
    void blocksIpThatSpraysManyAccounts() {
        LoginRateLimiter limiter = new LoginRateLimiter(5, 20, Duration.ofMinutes(15), new MutableClock());
        for (int i = 0; i < 20; i++) limiter.recordFailure("user" + i + "@x.com", "6.6.6.6");
        assertTrue(limiter.isBlocked("fresh@x.com", "6.6.6.6"));
        assertFalse(limiter.isBlocked("fresh@x.com", "7.7.7.7"));
    }

    @Test
    void successClearsAccountCounter() {
        LoginRateLimiter limiter = new LoginRateLimiter(5, 20, Duration.ofMinutes(15), new MutableClock());
        for (int i = 0; i < 4; i++) limiter.recordFailure("b@x.com", "1.1.1.1");
        limiter.recordSuccess("b@x.com");
        limiter.recordFailure("b@x.com", "1.1.1.1");
        assertFalse(limiter.isBlocked("b@x.com", "2.2.2.2"));
    }

    /** ST-011 at the service level: correct password is refused while the account is locked. */
    @Test
    void st011_lockedAccountRefusesEvenTheCorrectPassword() {
        com.suam.support.FakeUsers users = new com.suam.support.FakeUsers();
        com.suam.model.User u = users.add(1, "Suhib Amro", "suhib@example.com", com.suam.model.Role.ADMIN, true);
        PasswordHasher hasher = new PasswordHasher(PasswordHasher.MIN_COST);
        u.setPasswordHash(hasher.hash("correct-horse-42"));
        com.suam.support.FakeUsers.FakeAudit audit = new com.suam.support.FakeUsers.FakeAudit();
        com.suam.service.AuthService auth = new com.suam.service.AuthService(users, audit, hasher,
                new LoginRateLimiter(5, 20, Duration.ofMinutes(15), new MutableClock()));

        for (int i = 0; i < 5; i++) {
            assertEquals(com.suam.service.AuthService.Outcome.INVALID, auth.login("suhib@example.com", "wrong-" + i, "198.51.100.4").outcome());
        }
        assertEquals(com.suam.service.AuthService.Outcome.LOCKED, auth.login("suhib@example.com", "correct-horse-42", "198.51.100.4").outcome());
        assertEquals(com.suam.service.AuthService.Outcome.LOCKED, auth.login("SUHIB@example.com", "correct-horse-42", "192.0.2.9").outcome(),
                "lock follows the account, not the IP or letter case");
        assertTrue(audit.actions.contains("LOGIN_BLOCKED"));
    }

    @Test
    void expiredEntriesAreSweptSoMemoryStaysBounded() {
        MutableClock clock = new MutableClock();
        LoginRateLimiter limiter = new LoginRateLimiter(5, 1_000_000, Duration.ofMinutes(15), clock);
        for (int i = 0; i < 1000; i++) limiter.recordFailure("spray" + i + "@x.com", "10.0.0." + (i % 50));
        assertTrue(limiter.trackedKeys() >= 1000);
        clock.now = clock.now.plus(Duration.ofMinutes(16));
        for (int i = 0; i < LoginRateLimiter.SWEEP_EVERY; i++) limiter.recordFailure("late" + (i % 3) + "@x.com", "10.9.9.9");
        assertTrue(limiter.trackedKeys() < 10, "old keys removed, only the fresh ones remain: " + limiter.trackedKeys());
    }
}
