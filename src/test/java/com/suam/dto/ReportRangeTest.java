package com.suam.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ReportRangeTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    @Test
    void presets() {
        assertEquals(LocalDate.of(2026, 11, 24), ReportRange.of("7d", null, null, TODAY).getFrom());
        assertEquals(LocalDate.of(2026, 11, 1), ReportRange.of("month", null, null, TODAY).getFrom());
        ReportRange last = ReportRange.of("lastmonth", null, null, TODAY);
        assertEquals(LocalDate.of(2026, 10, 1), last.getFrom());
        assertEquals(LocalDate.of(2026, 10, 31), last.getTo());
        assertEquals(30, ReportRange.of("bogus", null, null, TODAY).getDays(), "unknown preset → last 30 days");
    }

    @Test
    void customRangeIsSanitised() {
        ReportRange swapped = ReportRange.of("custom", "2026-11-20", "2026-11-10", TODAY);
        assertEquals(LocalDate.of(2026, 11, 10), swapped.getFrom());
        assertEquals(LocalDate.of(2026, 11, 20), swapped.getTo());
        ReportRange future = ReportRange.of("custom", "2026-11-01", "2027-05-01", TODAY);
        assertEquals(TODAY, future.getTo(), "no future end dates");
        ReportRange huge = ReportRange.of("custom", "2020-01-01", "2026-11-30", TODAY);
        assertEquals(366, huge.getDays(), "capped at one year");
        assertEquals("range=custom&from=2026-11-10&to=2026-11-20", swapped.getQuery());
    }
}
