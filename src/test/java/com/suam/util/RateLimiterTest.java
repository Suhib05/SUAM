package com.suam.util;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class RateLimiterTest {

    private static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-11-18T12:00:00Z");
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void allowsUpToMaxThenBlocksUntilWindowPasses() {
        MutableClock clock = new MutableClock();
        RateLimiter limiter = new RateLimiter(3, Duration.ofMinutes(15), clock);
        assertTrue(limiter.tryAcquire("1.2.3.4"));
        assertTrue(limiter.tryAcquire("1.2.3.4"));
        assertTrue(limiter.tryAcquire("1.2.3.4"));
        assertFalse(limiter.tryAcquire("1.2.3.4"));
        assertTrue(limiter.tryAcquire("5.6.7.8"), "keys are independent");
        clock.now = clock.now.plus(Duration.ofMinutes(16));
        assertTrue(limiter.tryAcquire("1.2.3.4"));
    }

    @Test
    void keysAreCaseInsensitive() {
        RateLimiter limiter = new RateLimiter(1, Duration.ofMinutes(15), new MutableClock());
        assertTrue(limiter.tryAcquire("Suhib@Example.com"));
        assertFalse(limiter.tryAcquire("suhib@example.com"));
    }

    @Test
    void sweepRemovesExpiredKeys() {
        MutableClock clock = new MutableClock();
        RateLimiter limiter = new RateLimiter(3, Duration.ofMinutes(15), clock);
        for (int i = 0; i < 150; i++) limiter.tryAcquire("ip-" + i);
        assertEquals(150, limiter.trackedKeys());
        clock.now = clock.now.plus(Duration.ofMinutes(20));
        limiter.sweep();
        assertEquals(0, limiter.trackedKeys());
    }
}
