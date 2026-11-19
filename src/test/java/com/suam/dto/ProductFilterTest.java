package com.suam.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProductFilterTest {

    @Test
    void unknownValuesFallBackToDefaults() {
        ProductFilter f = ProductFilter.from("  ", "abc", "DROP TABLE", "price; --", "-4");
        assertEquals("", f.getQ());
        assertNull(f.getCategoryId());
        assertEquals("all", f.getStatus());
        assertEquals("name", f.getSort());
        assertEquals(1, f.getPage());
        assertFalse(f.isFiltered());
    }

    @Test
    void buildsEncodedQueryStrings() {
        ProductFilter f = ProductFilter.from("tee & co", "3", "low", "stock", "2");
        assertEquals("q=tee+%26+co&category=3&status=low&sort=stock&", f.getQueryWithoutPage());
        assertEquals("q=tee+%26+co&category=3&sort=stock&", f.getQueryWithoutStatus());
        assertEquals(12, f.getOffset());
        assertTrue(f.isFiltered());
    }

    @Test
    void pageResultMaths() {
        PageResult<String> r = new PageResult<>(java.util.List.of(), 25, 3, 12);
        assertEquals(3, r.getPageCount());
        assertEquals(25, r.getFirstItem());
        assertEquals(25, r.getLastItem());
        assertTrue(r.isHasPrevious());
        assertFalse(r.isHasNext());
        assertEquals(0, new PageResult<String>(java.util.List.of(), 0, 1, 12).getFirstItem());
    }
}
