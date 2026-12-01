package com.suam.it;

import com.suam.config.Database;
import com.suam.config.Services;
import com.suam.dao.Jdbc;
import com.suam.dao.UserDao;
import com.suam.dto.SessionUser;
import com.suam.model.Role;
import com.suam.util.PasswordHasher;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;

import java.util.UUID;

/**
 * Base class for integration tests that run against a real PostgreSQL database with the
 * SUAM schema and sample data (database/00–06). They run when SUAM_IT=1 is set together with
 * SUAM_DB_URL / SUAM_DB_USER / SUAM_DB_PASSWORD (the CI "database" job does this) and are
 * skipped otherwise, so `mvn verify` still works on a laptop without a database.
 *
 * The connection uses the restricted suam_app login, so these tests also prove the
 * least-privilege grants are sufficient for every real workflow.
 */
abstract class DatabaseIT {

    static final String IP = "198.51.100.10";
    static final PasswordHasher HASHER = new PasswordHasher(PasswordHasher.MIN_COST);
    private static boolean started;

    @BeforeAll
    static void startDatabase() {
        Assumptions.assumeTrue("1".equals(System.getenv("SUAM_IT")), "SUAM_IT=1 not set — skipping database integration tests");
        synchronized (DatabaseIT.class) {
            if (!started) {
                Database.startFromEnvironment();
                started = true;
            }
        }
    }

    /** Creates an active user with a unique email and returns its session identity. */
    static SessionUser newUser(Role role, String password) {
        String email = "it-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        long id = new UserDao().insertActive("IT " + role, email, HASHER.hash(password), role);
        return SessionUser.from(new UserDao().findById(id).orElseThrow());
    }

    static SessionUser newUser(Role role) {
        return newUser(role, "integration-test-1");
    }

    static int stock(long productId) {
        return Jdbc.one("SELECT stock_quantity FROM products WHERE id = ?", rs -> rs.getInt(1), productId).orElseThrow();
    }

    /** Sets a product's stock through the real adjustment service (so the ledger stays balanced). */
    static void setStock(SessionUser admin, long productId, int qty) {
        if (stock(productId) != qty) {
            Services.inventory().adjust(admin, productId, "SET", String.valueOf(qty), "COUNT", "test setup", IP);
        }
    }

    /** A fresh active product so tests never interfere with each other. */
    static long newProduct(SessionUser admin, int stock) {
        String sku = "IT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        long category = Jdbc.one("SELECT id FROM categories WHERE active ORDER BY id LIMIT 1", rs -> rs.getLong(1)).orElseThrow();
        return Services.products().create(admin, com.suam.dto.ProductForm.of(sku, "IT Tee " + sku, "integration test",
                String.valueOf(category), "20.00", String.valueOf(stock), "2"), IP);
    }

    /** Every product's stock must equal the sum of its ledger. */
    static long unbalancedProducts() {
        return Jdbc.count("""
                SELECT COUNT(*) FROM (
                  SELECT p.id FROM products p LEFT JOIN inventory_transactions t ON t.product_id = p.id
                  GROUP BY p.id HAVING p.stock_quantity <> COALESCE(SUM(t.quantity_change), 0)) x
                """);
    }
}
