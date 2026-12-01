package com.suam.it;

import com.suam.config.Services;
import com.suam.dao.Jdbc;
import com.suam.dto.Cart;
import com.suam.dto.SessionUser;
import com.suam.exception.ValidationException;
import com.suam.model.Role;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Checkout and cancellation against the real database: atomicity, no overselling, reverse once. */
class SalesIT extends DatabaseIT {

    private static long sale(SessionUser user, long productId, int qty) {
        Cart cart = new Cart();
        cart.add(productId, qty);
        return Services.sales().checkout(user, cart, IP);
    }

    @Test
    void checkoutDeductsStockAndWritesSaleLinesAndLedgerTogether() {
        SessionUser admin = newUser(Role.ADMIN);
        SessionUser staff = newUser(Role.STAFF);
        long product = newProduct(admin, 10);

        long saleId = sale(staff, product, 3);

        assertEquals(7, stock(product));
        assertEquals(new BigDecimal("60.00"), Jdbc.one("SELECT total_amount FROM sales WHERE id = ?", rs -> rs.getBigDecimal(1), saleId).orElseThrow());
        assertEquals(3L, Jdbc.count("SELECT SUM(quantity) FROM sale_items WHERE sale_id = ?", saleId));
        assertEquals(-3L, Jdbc.count("SELECT SUM(quantity_change) FROM inventory_transactions WHERE reference_type = 'SALE' AND reference_id = ? AND transaction_type = 'SALE'", saleId));
        assertEquals(0, unbalancedProducts());
    }

    @Test
    void insufficientStockRollsBackEverything() {
        SessionUser admin = newUser(Role.ADMIN);
        long product = newProduct(admin, 2);
        long other = newProduct(admin, 5);
        long salesBefore = Jdbc.count("SELECT COUNT(*) FROM sales");

        Cart cart = new Cart();
        cart.add(other, 1);       // this line alone would be fine …
        cart.add(product, 3);     // … but this one can't be filled
        assertThrows(ValidationException.class, () -> Services.sales().checkout(admin, cart, IP));

        assertEquals(salesBefore, Jdbc.count("SELECT COUNT(*) FROM sales"), "no sale row");
        assertEquals(2, stock(product));
        assertEquals(5, stock(other), "the valid line was rolled back too");
        assertFalse(cart.isEmpty(), "cart kept so the cashier can fix it");
    }

    @Test
    void concurrentTillsCannotOversellTheLastUnits() throws Exception {
        SessionUser admin = newUser(Role.ADMIN);
        long product = newProduct(admin, 5);
        int tills = 8;
        ExecutorService pool = Executors.newFixedThreadPool(tills);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < tills; i++) {
            results.add(pool.submit(() -> {
                go.await();
                try {
                    sale(admin, product, 1);
                    return true;
                } catch (ValidationException soldOut) {
                    return false;
                }
            }));
        }
        go.countDown();
        int sold = 0;
        for (Future<Boolean> f : results) if (f.get(60, TimeUnit.SECONDS)) sold++;
        pool.shutdown();

        assertEquals(5, sold, "exactly the 5 units in stock were sold");
        assertEquals(0, stock(product), "never negative");
        assertEquals(0, unbalancedProducts());
    }

    @Test
    void cancellationRestoresStockExactlyOnceAndKeepsHistory() {
        SessionUser admin = newUser(Role.ADMIN);
        long product = newProduct(admin, 10);
        long saleId = sale(admin, product, 4);
        assertEquals(6, stock(product));

        Services.sales().cancel(admin, saleId, "customer changed mind", IP);
        assertEquals(10, stock(product));
        assertThrows(ValidationException.class, () -> Services.sales().cancel(admin, saleId, "again", IP));
        assertEquals(10, stock(product), "second cancel changed nothing");

        assertEquals("CANCELLED", Jdbc.one("SELECT status FROM sales WHERE id = ?", rs -> rs.getString(1), saleId).orElseThrow());
        assertEquals(1L, Jdbc.count("SELECT COUNT(*) FROM sale_items WHERE sale_id = ?", saleId), "lines kept");
        assertEquals(1L, Jdbc.count("SELECT COUNT(*) FROM inventory_transactions WHERE reference_id = ? AND transaction_type = 'SALE_REVERSAL'", saleId));
        assertEquals(0, unbalancedProducts());
    }

    @Test
    void staffCannotCancelSales() {
        SessionUser admin = newUser(Role.ADMIN);
        SessionUser staff = newUser(Role.STAFF);
        long product = newProduct(admin, 3);
        long saleId = sale(staff, product, 1);
        assertThrows(com.suam.exception.ForbiddenException.class, () -> Services.sales().cancel(staff, saleId, "nope", IP));
        assertEquals(2, stock(product));
    }
}
