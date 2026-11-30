package com.suam.service;

import com.suam.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static com.suam.service.InventoryService.Mode.*;
import static org.junit.jupiter.api.Assertions.*;

class InventoryServiceTest {

    @Test
    void adjustmentMaths() {
        assertEquals(5, InventoryService.change(ADD, 10, 5));
        assertEquals(-3, InventoryService.change(REMOVE, 10, 3));
        assertEquals(-4, InventoryService.change(SET, 10, 6), "counted 6 when system said 10");
        assertEquals(7, InventoryService.change(SET, 0, 7));
    }

    @Test
    void inputValidation() {
        assertEquals(SET, InventoryService.parseMode("SET"));
        assertThrows(ValidationException.class, () -> InventoryService.parseMode("DELETE"));
        assertEquals(0, InventoryService.parseQty("0", 0));
        assertThrows(ValidationException.class, () -> InventoryService.parseQty("0", 1));
        assertThrows(ValidationException.class, () -> InventoryService.parseQty("-1", 0));
        assertThrows(ValidationException.class, () -> InventoryService.parseQty("1.5", 1));
        assertThrows(ValidationException.class, () -> InventoryService.parseQty("999999999", 1));
    }
}
