package com.suam.filter;

import com.suam.model.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Server-side authorization: Staff can never reach admin routes, whatever the menu shows. */
class AuthenticationFilterTest {

    @Test
    void staffBlockedFromAdminRoutes() {
        assertFalse(AuthenticationFilter.isAllowed("/users", Role.STAFF));
        assertFalse(AuthenticationFilter.isAllowed("/users/7/edit", Role.STAFF));
        assertFalse(AuthenticationFilter.isAllowed("/purchase-orders/new", Role.STAFF));
        assertFalse(AuthenticationFilter.isAllowed("/inventory/adjust", Role.STAFF));
        assertFalse(AuthenticationFilter.isAllowed("/products/new", Role.STAFF));
        assertFalse(AuthenticationFilter.isAllowed("/reports/sales.csv", Role.STAFF));
        assertFalse(AuthenticationFilter.isAllowed("/audit", Role.STAFF));
        assertFalse(AuthenticationFilter.isAllowed("/suppliers/3/edit", Role.STAFF));
    }

    @Test
    void staffAllowedOnSharedRoutes() {
        assertTrue(AuthenticationFilter.isAllowed("/dashboard", Role.STAFF));
        assertTrue(AuthenticationFilter.isAllowed("/sales/new", Role.STAFF));
        assertTrue(AuthenticationFilter.isAllowed("/inventory", Role.STAFF));
        assertTrue(AuthenticationFilter.isAllowed("/usersettings", Role.STAFF), "prefix match is per path segment");
        assertTrue(AuthenticationFilter.isAllowed("/settings", Role.STAFF), "everyone manages their own profile");
    }

    @Test
    void adminAllowedEverywhere() {
        assertTrue(AuthenticationFilter.isAllowed("/users", Role.ADMIN));
        assertTrue(AuthenticationFilter.isAllowed("/settings", Role.ADMIN));
    }
}
