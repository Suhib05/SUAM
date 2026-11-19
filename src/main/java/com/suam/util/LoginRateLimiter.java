package com.suam.util;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding-window limiter for failed logins (security test ST-011).
 *
 * <ul>
 *   <li>Per account: {@code maxPerAccount} failures inside {@code window} locks that email.</li>
 *   <li>Per IP: {@code maxPerIp} failures inside {@code window} blocks that address.</li>
 * </ul>
 * While locked, even correct credentials are refused. A successful login clears the account counter.
 * Single-node only; a multi-server deployment would move this to the database or a shared cache.
 */
public final class LoginRateLimiter {

    private final int maxPerAccount;
    private final int maxPerIp;
    private final Duration window;
    private final Clock clock;

    private final Map<String, Deque<Instant>> byAccount = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> byIp = new ConcurrentHashMap<>();

    public LoginRateLimiter(int maxPerAccount, int maxPerIp, Duration window, Clock clock) {
        this.maxPerAccount = maxPerAccount;
        this.maxPerIp = maxPerIp;
        this.window = window;
        this.clock = clock;
    }

    public static LoginRateLimiter defaults() {
        return new LoginRateLimiter(5, 20, Duration.ofMinutes(15), Clock.systemUTC());
    }

    public boolean isBlocked(String email, String ip) {
        return count(byAccount, key(email)) >= maxPerAccount || count(byIp, ip) >= maxPerIp;
    }

    public void recordFailure(String email, String ip) {
        Instant now = clock.instant();
        add(byAccount, key(email), now);
        add(byIp, ip, now);
    }

    public void recordSuccess(String email) {
        byAccount.remove(key(email));
    }

    private static String key(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private void add(Map<String, Deque<Instant>> map, String key, Instant now) {
        if (key == null) {
            return;
        }
        Deque<Instant> q = map.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            prune(q);
            q.addLast(now);
        }
    }

    private int count(Map<String, Deque<Instant>> map, String key) {
        if (key == null) {
            return 0;
        }
        Deque<Instant> q = map.get(key);
        if (q == null) {
            return 0;
        }
        synchronized (q) {
            prune(q);
            if (q.isEmpty()) {
                map.remove(key, q);
            }
            return q.size();
        }
    }

    private void prune(Deque<Instant> q) {
        Instant cutoff = clock.instant().minus(window);
        while (!q.isEmpty() && q.peekFirst().isBefore(cutoff)) {
            q.removeFirst();
        }
    }
}
