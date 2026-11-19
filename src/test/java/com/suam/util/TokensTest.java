package com.suam.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TokensTest {

    @Test
    void tokensAreUrlSafeUniqueAndHashed() {
        String a = Tokens.newToken();
        String b = Tokens.newToken();
        assertNotEquals(a, b);
        assertTrue(Tokens.looksValid(a), a);
        assertEquals(64, Tokens.sha256Hex(a).length());
        assertEquals(Tokens.sha256Hex(a), Tokens.sha256Hex(a));
        assertNotEquals(a, Tokens.sha256Hex(a));
    }

    @Test
    void rejectsMalformedTokensBeforeTheDatabase() {
        assertFalse(Tokens.looksValid(null));
        assertFalse(Tokens.looksValid("short"));
        assertFalse(Tokens.looksValid("' OR 1=1 --' OR 1=1 --' OR 1=1 --' OR 1=1"));
    }
}
