package com.suam.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DashboardServiceTest {

    @Test
    void percentChange() {
        assertEquals(12.6, DashboardService.percentChange(new BigDecimal("1245.00"), new BigDecimal("1105.70")));
        assertEquals(-50.0, DashboardService.percentChange(new BigDecimal("50"), new BigDecimal("100")));
        assertNull(DashboardService.percentChange(new BigDecimal("50"), BigDecimal.ZERO), "no baseline → no %");
    }

    @Test
    void niceAxis() {
        assertEquals(1600, DashboardService.niceAxisMax(1437));
        assertEquals(2000, DashboardService.niceAxisMax(1900));
        assertEquals(400, DashboardService.niceAxisMax(0));
        assertEquals(100, DashboardService.niceAxisMax(83));
        assertTrue(DashboardService.niceAxisMax(12345) >= 12345);
    }

    @Test
    void sparklineFitsViewBox() {
        String pts = DashboardService.sparkline(List.of(0.0, 10.0, 5.0));
        assertEquals("0.0,30.0 50.0,2.0 100.0,16.0", pts);
        assertEquals("0.0,16.0 100.0,16.0", DashboardService.sparkline(List.of(3.0, 3.0)));
    }

    @Test
    void greeting() {
        assertEquals("Good Morning", DashboardService.greeting(LocalTime.of(8, 0)));
        assertEquals("Good Afternoon", DashboardService.greeting(LocalTime.of(13, 0)));
        assertEquals("Good Evening", DashboardService.greeting(LocalTime.of(20, 27)));
        assertEquals("Good Evening", DashboardService.greeting(LocalTime.of(2, 0)));
    }
}
