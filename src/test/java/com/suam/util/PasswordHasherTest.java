package com.suam.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher(PasswordHasher.MIN_COST);

    @Test
    void hashIsBcryptAndVerifies() {
        String hash = hasher.hash("correct horse 42");
        assertTrue(hash.startsWith("$2a$10$"));
        assertTrue(hasher.matches("correct horse 42", hash));
        assertFalse(hasher.matches("wrong password 42", hash));
    }

    @Test
    void sameInputGetsDifferentSalt() {
        assertNotEquals(hasher.hash("same-password-1"), hasher.hash("same-password-1"));
    }

    @Test
    void malformedOrDisabledHashNeverMatches() {
        assertFalse(hasher.matches("anything", "!"));
        assertFalse(hasher.matches("anything", null));
        assertFalse(hasher.matches(null, hasher.hash("x1234567890a")));
        assertFalse(hasher.matches("anything", "$2a$10$tooShort"));
    }

    @Test
    void rejectsUnsafeCost() {
        assertThrows(IllegalArgumentException.class, () -> new PasswordHasher(4));
        assertThrows(IllegalArgumentException.class, () -> new PasswordHasher(31));
    }
}
