package com.suam.dto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class CartTest {

    @Test
    void addsMergesAndClamps() {
        Cart c = new Cart();
        c.add(1, 2);
        c.add(1, 3);
        c.add(2, 1);
        assertEquals(Integer.valueOf(5), c.getLines().get(1L));
        assertEquals(6, c.getUnits());
        c.add(2, 5000);
        assertEquals(Integer.valueOf(Cart.MAX_QTY), c.getLines().get(2L));
        c.set(1, 0);
        assertFalse(c.getLines().containsKey(1L));
    }

    @Test
    void rejectsTooManyLinesAndBadPaymentMethods() {
        Cart c = new Cart();
        for (long i = 1; i <= Cart.MAX_LINES; i++) assertTrue(c.add(i, 1));
        assertFalse(c.add(999, 1));
        c.setPaymentMethod("BITCOIN");
        assertEquals("CARD", c.getPaymentMethod());
        c.setPaymentMethod("CASH");
        assertEquals("CASH", c.getPaymentMethod());
        c.clear();
        assertTrue(c.isEmpty());
        assertEquals("CARD", c.getPaymentMethod());
    }

    @Test
    void lineProblems() {
        assertNull(new SaleLine(1, "A", "Tee", "T-Shirts", 2, BigDecimal.TEN, 5, true).getProblem());
        assertEquals("Only 1 in stock", new SaleLine(1, "A", "Tee", "T-Shirts", 2, BigDecimal.TEN, 1, true).getProblem());
        assertEquals("Out of stock", new SaleLine(1, "A", "Tee", "T-Shirts", 1, BigDecimal.TEN, 0, true).getProblem());
        assertEquals("No longer for sale", new SaleLine(1, "A", "Tee", "T-Shirts", 1, BigDecimal.TEN, 9, false).getProblem());
        assertEquals(new BigDecimal("20"), new SaleLine(1, "A", "Tee", "T-Shirts", 2, BigDecimal.TEN, 5, true).getLineTotal());
    }
}
