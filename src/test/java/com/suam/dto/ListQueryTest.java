package com.suam.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ListQueryTest {

    @Test
    void sanitisesEverything() {
        ListQuery q = ListQuery.of("  layla  ", "evil'; --", Set.of("all", "completed"), "all",
                "2026-11-20", "2026-11-01", "abc", "-4", 15);
        assertEquals("layla", q.getQ());
        assertEquals("all", q.getStatus());
        assertEquals(LocalDate.of(2026, 11, 1), q.getFrom(), "swapped");
        assertNull(q.getRefId());
        assertEquals(1, q.getPage());
        assertEquals("q=layla&status=all&from=2026-11-01&to=2026-11-20&", q.getQueryWithoutPage());
    }

    @Test
    void offsets() {
        ListQuery q = ListQuery.of(null, null, Set.of(), "x", null, null, "7", "3", 20);
        assertEquals(40, q.getOffset());
        assertEquals(Long.valueOf(7), q.getRefId());
        assertFalse(ListQuery.of("", null, Set.of(), "x", null, null, null, null, 5).isFiltered());
    }
}
