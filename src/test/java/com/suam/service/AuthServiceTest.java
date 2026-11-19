package com.suam.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthServiceTest {

    @Test
    void masksEmailsInAuditDetails() {
        assertEquals("la***@example.com", AuthService.mask("layla@example.com"));
        assertEquals("a***@x.com", AuthService.mask("ab@x.com"));
        assertEquals("(blank)", AuthService.mask(""));
        assertEquals("no***", AuthService.mask("noatsign"));
    }
}
