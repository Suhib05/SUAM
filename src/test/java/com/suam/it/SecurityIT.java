package com.suam.it;

import com.suam.config.Database;
import com.suam.config.Services;
import com.suam.dao.Jdbc;
import com.suam.dto.ListQuery;
import com.suam.dto.SessionUser;
import com.suam.model.Customer;
import com.suam.model.Role;
import com.suam.service.AuthService;
import com.suam.service.CustomerService;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** ST-028 / ST-031 and the least-privilege grants, against the real database. */
class SecurityIT extends DatabaseIT {

    private static final String[] INJECTIONS = {
            "' OR '1'='1", "x'; DROP TABLE customers; --", "1 OR 1=1", "%' UNION SELECT password_hash FROM users --", "\\'; --"};

    @Test
    void st031_injectionAttemptsInSearchAreJustText() {
        SessionUser staff = newUser(Role.STAFF);
        long customers = Jdbc.count("SELECT COUNT(*) FROM customers");
        long users = Jdbc.count("SELECT COUNT(*) FROM users");
        for (String attack : INJECTIONS) {
            ListQuery q = ListQuery.of(attack, "name", CustomerService.SORTS, "name", null, null, null, "1", 15);
            assertEquals(0, Services.customers().search(q).getItems().size(), attack);
            assertEquals(0, Services.search().search(staff, attack).getTotal(), attack);
        }
        assertEquals(customers, Jdbc.count("SELECT COUNT(*) FROM customers"), "table intact");
        assertEquals(users, Jdbc.count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void st031_injectionInTheLoginFormDoesNotSignAnyoneIn() {
        newUser(Role.ADMIN);
        for (String attack : new String[]{"' OR '1'='1' --", "admin@example.com' --", "\" OR \"\"=\""}) {
            AuthService.LoginResult r = Services.auth().login(attack, "' OR '1'='1", "203.0.113." + attack.length());
            assertNotEquals(AuthService.Outcome.SUCCESS, r.outcome(), attack);
            assertNull(r.user());
        }
    }

    @Test
    void st028_scriptPayloadIsStoredAsPlainTextNotSanitisedAway() {
        SessionUser staff = newUser(Role.STAFF);
        String payload = "<script>alert('xss')</script> Mallory";
        long id = Services.customers().create(staff, payload, null, null, IP);
        Customer c = Services.customers().get(id);
        assertEquals(payload, c.getFullName(), "stored exactly; encoding happens when rendering (checked by the e2e job)");
    }

    @Test
    void appLoginCannotDeleteOrRewriteHistory() throws SQLException {
        try (Connection c = Database.getConnection(); Statement st = c.createStatement()) {
            for (String sql : Set.of("DELETE FROM sales", "DELETE FROM sale_items", "UPDATE sale_items SET quantity = 1",
                    "DELETE FROM inventory_transactions", "DELETE FROM audit_logs", "DELETE FROM customers",
                    "DELETE FROM products", "DELETE FROM users", "DROP TABLE audit_logs")) {
                SQLException e = assertThrows(SQLException.class, () -> st.execute(sql), sql);
                assertTrue(Set.of("42501", "42P01").contains(e.getSQLState()) || e.getMessage().contains("must be owner"),
                        sql + " → " + e.getSQLState() + " " + e.getMessage());
            }
            assertFalse(Jdbc.one(c, "SELECT rolsuper FROM pg_roles WHERE rolname = current_user", rs -> rs.getBoolean(1)).orElseThrow(),
                    "app login must not be a superuser");
        }
    }
}
