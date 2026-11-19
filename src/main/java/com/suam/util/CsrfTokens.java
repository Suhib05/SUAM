package com.suam.util;

import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Synchronizer-token CSRF protection: one random token per session, sent with every
 * state-changing form as the hidden field {@value #PARAM}.
 */
public final class CsrfTokens {

    public static final String SESSION_KEY = "suam.csrf";
    public static final String PARAM = "_csrf";

    private static final SecureRandom RANDOM = new SecureRandom();

    private CsrfTokens() {
    }

    public static String getOrCreate(HttpSession session) {
        String token = (String) session.getAttribute(SESSION_KEY);
        if (token == null) {
            token = newToken();
            session.setAttribute(SESSION_KEY, token);
        }
        return token;
    }

    /** Issue a fresh token, e.g. right after login. */
    public static String rotate(HttpSession session) {
        String token = newToken();
        session.setAttribute(SESSION_KEY, token);
        return token;
    }

    public static boolean isValid(HttpSession session, String submitted) {
        if (session == null || submitted == null) {
            return false;
        }
        String expected = (String) session.getAttribute(SESSION_KEY);
        return constantTimeEquals(expected, submitted);
    }

    static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
