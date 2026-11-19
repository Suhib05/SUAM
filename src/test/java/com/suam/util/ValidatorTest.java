package com.suam.util;

import com.suam.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidatorTest {

    @Test
    void normalisesEmail() {
        assertEquals("suhib@example.com", Validator.requireEmail("  Suhib@Example.COM "));
    }

    @Test
    void rejectsBadEmail() {
        assertThrows(ValidationException.class, () -> Validator.requireEmail("not-an-email"));
        assertThrows(ValidationException.class, () -> Validator.requireEmail("a@b"));
        assertThrows(ValidationException.class, () -> Validator.requireEmail(" "));
    }

    @Test
    void passwordPolicy() {
        assertDoesNotThrow(() -> Validator.requireNewPassword("olive-and-wood-2026", "olive-and-wood-2026"));
        assertThrows(ValidationException.class, () -> Validator.requireNewPassword("short1", "short1"));
        assertThrows(ValidationException.class, () -> Validator.requireNewPassword("onlylettershere", "onlylettershere"));
        assertThrows(ValidationException.class, () -> Validator.requireNewPassword("abcdefghij12", "abcdefghij13"));
        assertThrows(ValidationException.class, () -> Validator.requireNewPassword("a1".repeat(40), "a1".repeat(40)));
    }

    @Test
    void textLength() {
        assertEquals("Suhib", Validator.requireText(" Suhib ", "Name", 10));
        assertThrows(ValidationException.class, () -> Validator.requireText("x".repeat(11), "Name", 10));
    }
}
