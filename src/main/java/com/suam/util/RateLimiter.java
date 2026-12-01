package com.suam.util;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Generic sliding-window limiter: at most {@code max} actions per key within {@code window}.
 * Used for account requests and password-reset emails (keyed by IP and by email).
 */
public final class RateLimiter {

    private final int max;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Deque<Instant>> hits = new ConcurrentHashMap<>();
    private final java.util.concurrent.atomic.AtomicInteger sinceSweep = new java.util.concurrent.atomic.AtomicInteger();

    public RateLimiter(int max, Duration window, Clock clock) {
        this.max = max;
        this.window = window;
        this.clock = clock;
    }

    public RateLimiter(int max, Duration window) {
        this(max, window, Clock.systemUTC());
    }

    /** Records the attempt and returns true if it is within the limit. */
    public boolean tryAcquire(String key) {
        if (sinceSweep.incrementAndGet() >= 200) {
            sinceSweep.set(0);
            sweep();
        }
        if (key == null) {
            key = "";
        }
        Deque<Instant> q = hits.computeIfAbsent(key.toLowerCase(), k -> new ArrayDeque<>());
        synchronized (q) {
            Instant cutoff = clock.instant().minus(window);
            while (!q.isEmpty() && q.peekFirst().isBefore(cutoff)) {
                q.removeFirst();
            }
            if (q.size() >= max) {
                return false;
            }
            q.addLast(clock.instant());
            return true;
        }
    }

    /** Drops keys whose attempts have all expired, so memory stays bounded. */
    public void sweep() {
        Instant cutoff = clock.instant().minus(window);
        hits.forEach((k, q) -> {
            synchronized (q) {
                while (!q.isEmpty() && q.peekFirst().isBefore(cutoff)) q.removeFirst();
                if (q.isEmpty()) hits.remove(k, q);
            }
        });
    }

    public int trackedKeys() {
        return hits.size();
    }
}
