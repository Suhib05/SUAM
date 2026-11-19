package com.suam.service;

import com.suam.exception.ValidationException;
import com.suam.model.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserAdminServiceTest {

    @Test
    void onlyKnownRolesAreAccepted() {
        assertEquals(Role.ADMIN, UserAdminService.parseRole("ADMIN"));
        assertEquals(Role.STAFF, UserAdminService.parseRole("STAFF"));
        assertThrows(ValidationException.class, () -> UserAdminService.parseRole("SUPERUSER"));
        assertThrows(ValidationException.class, () -> UserAdminService.parseRole(null));
        assertThrows(ValidationException.class, () -> UserAdminService.parseRole("admin"));
    }

    @Test
    void unknownStatusFallsBackToActive() {
        assertEquals("pending", UserAdminService.normaliseStatus("pending"));
        assertEquals("active", UserAdminService.normaliseStatus("'; DROP TABLE users;--"));
        assertEquals("active", UserAdminService.normaliseStatus(null));
    }
}
