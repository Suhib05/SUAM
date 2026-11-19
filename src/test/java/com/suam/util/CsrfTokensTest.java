package com.suam.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CsrfTokensTest {

    @Test
    void constantTimeCompare() {
        assertTrue(CsrfTokens.constantTimeEquals("abc", "abc"));
        assertFalse(CsrfTokens.constantTimeEquals("abc", "abd"));
        assertFalse(CsrfTokens.constantTimeEquals("abc", null));
        assertFalse(CsrfTokens.constantTimeEquals(null, null));
    }
}
