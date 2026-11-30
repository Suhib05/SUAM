package com.suam.service;

import com.suam.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PurchaseOrderServiceTest {

    @Test
    void receivingNeverExceedsWhatIsOutstanding() {
        assertEquals(0, PurchaseOrderService.parseReceiveQty(null, 5));
        assertEquals(0, PurchaseOrderService.parseReceiveQty("", 5));
        assertEquals(5, PurchaseOrderService.parseReceiveQty("5", 5));
        assertThrows(ValidationException.class, () -> PurchaseOrderService.parseReceiveQty("6", 5));
        assertThrows(ValidationException.class, () -> PurchaseOrderService.parseReceiveQty("-1", 5));
        assertThrows(ValidationException.class, () -> PurchaseOrderService.parseReceiveQty("two", 5));
    }

    @Test
    void unitCostParsing() {
        assertEquals(new BigDecimal("18.50"), PurchaseOrderService.money("18.5"));
        assertEquals(new BigDecimal("1200.00"), PurchaseOrderService.money("$1,200"));
        assertThrows(ValidationException.class, () -> PurchaseOrderService.money("-1"));
        assertThrows(ValidationException.class, () -> PurchaseOrderService.money("1.999"));
        assertThrows(ValidationException.class, () -> PurchaseOrderService.money("abc"));
    }
}
