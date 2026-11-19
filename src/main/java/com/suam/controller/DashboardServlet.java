package com.suam.controller;

import com.suam.config.Services;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@WebServlet("/dashboard")
public class DashboardServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        LocalDate date = parseDate(req.getParameter("date"));
        req.setAttribute("view", Services.dashboard().build(date));
        req.setAttribute("activeNav", "dashboard");
        req.setAttribute("pageTitle", "Dashboard");
        req.setAttribute("pageSubtitle", "Operations Overview");
        render(req, res, "dashboard/index");
    }

    /** Accepts only strict ISO dates (yyyy-MM-dd); anything else means "today". */
    static LocalDate parseDate(String raw) {
        if (raw == null || raw.length() != 10) {
            return null;
        }
        try {
            LocalDate d = LocalDate.parse(raw);
            return d.getYear() < 2000 ? null : d;
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
