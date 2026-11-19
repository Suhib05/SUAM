package com.suam.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Temporary landing page for modules that are planned but not built yet, so every
 * sidebar link and quick action already resolves (and is already role-protected by
 * the authentication filter). Each module replaces its mapping here as it ships.
 */
@WebServlet(urlPatterns = {
        "/inventory", "/inventory/*",
        "/sales", "/sales/*",
        "/customers", "/customers/*",
        "/suppliers", "/suppliers/*",
        "/purchase-orders", "/purchase-orders/*",
        "/reports", "/reports/*",
        "/search"
})
public class ModuleServlet extends BaseServlet {

    private record Module(String nav, String title, String subtitle, String week, List<String> scope) {
    }

    private static final Map<String, Module> MODULES = Map.of(
            "/inventory", new Module("inventory", "Inventory", "Stock levels & movements", "Week 2",
                    List.of("Current stock with low-stock filter",
                            "Stock adjustments with reason (Admin) — never below zero",
                            "Full movement history filtered by product, type and date")),
            "/sales", new Module("sales", "Sales & Checkout", "Cart, checkout & history", "Week 2",
                    List.of("Multi-product cart with quantity editing",
                            "Stock validated and deducted in one transaction",
                            "Sales history and details; Admin can cancel and reverse")),
            "/customers", new Module("customers", "Customers", "Directory & purchase history", "Week 2",
                    List.of("Register and update customers", "Search the directory",
                            "Per-customer purchase history")),
            "/suppliers", new Module("suppliers", "Suppliers", "Supplier directory", "Week 2",
                    List.of("Register, update and deactivate suppliers",
                            "Purchase history preserved on deactivation")),
            "/purchase-orders", new Module("purchase-orders", "Purchase Orders", "Ordering & receiving", "Week 3",
                    List.of("Draft → Ordered → Partially received → Received",
                            "Record partial deliveries; only received units add stock",
                            "Ordered / received / outstanding per line")),
            "/reports", new Module("reports", "Reports", "Sales & inventory reports", "Week 3",
                    List.of("Sales by date range, revenue, count and best sellers",
                            "Inventory status report", "CSV export with the selected filters")),
            "/search", new Module("", "Search", "Products, customers, orders", "Week 3",
                    List.of("Search across customers and sales"))
    );

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String path = req.getServletPath();
        if (path.equals("/search")) {
            // Until global search exists, search the catalogue.
            String q = req.getParameter("q");
            redirect(req, res, "/products" + (q == null || q.isBlank() ? ""
                    : "?q=" + java.net.URLEncoder.encode(q.strip(), java.nio.charset.StandardCharsets.UTF_8)));
            return;
        }
        Module m = MODULES.get(path);
        if (m == null) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        req.setAttribute("activeNav", m.nav());
        req.setAttribute("pageTitle", m.title());
        req.setAttribute("pageSubtitle", m.subtitle());
        req.setAttribute("moduleWeek", m.week());
        req.setAttribute("moduleScope", m.scope());
        render(req, res, "common/module-pending");
    }
}
