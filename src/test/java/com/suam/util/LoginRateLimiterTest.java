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
}
