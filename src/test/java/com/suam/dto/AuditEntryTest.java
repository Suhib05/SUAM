package com.suam.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuditEntryTest {

    private static AuditEntry of(String action) {
        return new AuditEntry(1, LocalDateTime.of(2026, 11, 18, 21, 5), 1L, "Suhib", action, "USER", 1L, null, "::1");
    }

    @Test
    void labelsAndTones() {
        assertEquals("Login failed", of("LOGIN_FAILED").getActionLabel());
        assertEquals("danger", of("LOGIN_FAILED").getTone());
        assertEquals("ok", of("ACCESS_APPROVED").getTone());
        assertEquals("warn", of("PASSWORD_CHANGED").getTone());
        assertEquals("neutral", of("LOGOUT").getTone());
        assertEquals("Nov 18, 2026 9:05 PM", of("LOGOUT").getWhen());
    }
}
