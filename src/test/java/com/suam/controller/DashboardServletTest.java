package com.suam.controller;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DashboardServletTest {

    @Test
    void parsesOnlyStrictIsoDates() {
        assertEquals(LocalDate.of(2026, 11, 17), DashboardServlet.parseDate("2026-11-17"));
        assertNull(DashboardServlet.parseDate("2026-13-01"));
        assertNull(DashboardServlet.parseDate("1' OR '1'='1"));
        assertNull(DashboardServlet.parseDate(null));
        assertNull(DashboardServlet.parseDate("1999-01-01"));
    }
}
