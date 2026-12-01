package com.suam.it;

import com.suam.config.Services;
import com.suam.dao.Jdbc;
import com.suam.dto.SessionUser;
import com.suam.exception.ValidationException;
import com.suam.model.PurchaseOrder;
import com.suam.model.Role;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Partial receiving, over-receiving and stock adjustments against the real database. */
class PurchasingAndInventoryIT extends DatabaseIT {

    private static long supplier() {
        return Jdbc.one("SELECT id FROM suppliers WHERE active ORDER BY id LIMIT 1", rs -> rs.getLong(1)).orElseThrow();
    }

    @Test
    void partialDeliveriesAddOnlyWhatArrivedAndNeverMoreThanOrdered() {
        SessionUser admin = newUser(Role.ADMIN);
        long product = newProduct(admin, 0);
        long po = Services.purchaseOrders().create(admin, String.valueOf(supplier()), null, "IT order", IP);
        Services.purchaseOrders().addLine(admin, po, String.valueOf(product), "10", "7.50", IP);
        Services.purchaseOrders().markOrdered(admin, po, IP);
        long line = Services.purchaseOrders().get(admin, po).getLines().get(0).getId();

        assertEquals(4, Services.purchaseOrders().receive(admin, po, Map.of(line, "4"), "first box", IP));
        assertEquals(4, stock(product));
        assertEquals("PARTIALLY_RECEIVED", Services.purchaseOrders().get(admin, po).getStatus());

        assertThrows(ValidationException.class, () -> Services.purchaseOrders().receive(admin, po, Map.of(line, "7"), null, IP));
        assertEquals(4, stock(product), "rejected delivery changed nothing");

        Services.purchaseOrders().receive(admin, po, Map.of(line, "6"), "rest", IP);
        PurchaseOrder done = Services.purchaseOrders().get(admin, po);
        assertEquals("RECEIVED", done.getStatus());
        assertEquals(10, stock(product));
        assertEquals(2, done.getReceipts().size());
        assertThrows(ValidationException.class, () -> Services.purchaseOrders().receive(admin, po, Map.of(line, "1"), null, IP));
        assertEquals(0, unbalancedProducts());
    }

    @Test
    void linesAreFrozenOnceTheOrderIsPlaced() {
        SessionUser admin = newUser(Role.ADMIN);
        long product = newProduct(admin, 0);
        long po = Services.purchaseOrders().create(admin, String.valueOf(supplier()), null, null, IP);
        Services.purchaseOrders().addLine(admin, po, String.valueOf(product), "2", "1.00", IP);
        Services.purchaseOrders().markOrdered(admin, po, IP);
        long line = Services.purchaseOrders().get(admin, po).getLines().get(0).getId();
        assertThrows(ValidationException.class, () -> Services.purchaseOrders().addLine(admin, po, String.valueOf(product), "5", "1.00", IP));
        assertThrows(ValidationException.class, () -> Services.purchaseOrders().removeLine(admin, po, line, IP));
        assertEquals(1, Services.purchaseOrders().get(admin, po).getLines().size());
    }

    @Test
    void adjustmentsNeverGoNegativeAndRecordWhoWhyAndBeforeAfter() {
        SessionUser admin = newUser(Role.ADMIN);
        long product = newProduct(admin, 5);

        assertThrows(ValidationException.class,
                () -> Services.inventory().adjust(admin, product, "REMOVE", "6", "DAMAGED", null, IP));
        assertEquals(5, stock(product));

        Services.inventory().adjust(admin, product, "SET", "2", "COUNT", "shelf count", IP);
        assertEquals(2, stock(product));
        Object[] row = Jdbc.one("""
                SELECT previous_quantity, new_quantity, quantity_change, user_id, notes FROM inventory_transactions
                WHERE product_id = ? AND transaction_type = 'ADJUSTMENT' ORDER BY id DESC LIMIT 1
                """, rs -> new Object[]{rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getLong(4), rs.getString(5)}, product).orElseThrow();
        assertEquals(5, row[0]);
        assertEquals(2, row[1]);
        assertEquals(-3, row[2]);
        assertEquals(admin.getId(), row[3]);
        assertTrue(((String) row[4]).contains("Stock count correction"));
        assertTrue(((String) row[4]).contains("shelf count"));
    }

    @Test
    void staffCannotAdjustStock() {
        SessionUser admin = newUser(Role.ADMIN);
        SessionUser staff = newUser(Role.STAFF);
        long product = newProduct(admin, 5);
        assertThrows(com.suam.exception.ForbiddenException.class,
                () -> Services.inventory().adjust(staff, product, "ADD", "100", "FOUND", null, IP));
        assertEquals(5, stock(product));
    }
}
