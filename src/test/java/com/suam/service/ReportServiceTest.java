package com.suam.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceTest {

    @Test
    void barsScaleToTheBusiestDay() {
        Map<LocalDate, BigDecimal> days = new LinkedHashMap<>();
        days.put(LocalDate.of(2026, 11, 23), new BigDecimal("50"));
        days.put(LocalDate.of(2026, 11, 24), new BigDecimal("200"));
        days.put(LocalDate.of(2026, 11, 25), BigDecimal.ZERO);
        List<ReportService.Bar> bars = ReportService.bars(days);
        assertEquals(3, bars.size());
        assertEquals(25.0, bars.get(0).getHeightPct(), 0.001);
        assertEquals(100.0, bars.get(1).getHeightPct(), 0.001);
        assertEquals("Mon", bars.get(0).getLabel());
    }

    @Test
    void longRangesAreGroupedByWeek() {
        Map<LocalDate, BigDecimal> days = new LinkedHashMap<>();
        for (int i = 0; i < 140; i++) days.put(LocalDate.of(2026, 1, 1).plusDays(i), BigDecimal.ONE);
        List<ReportService.Bar> bars = ReportService.bars(days);
        assertEquals(20, bars.size());
        assertEquals(new BigDecimal("7"), bars.get(0).getAmount());
        assertTrue(bars.get(0).getTip().startsWith("Week of"));
    }
}
