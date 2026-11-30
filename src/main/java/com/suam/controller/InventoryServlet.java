package com.suam.controller;

import com.suam.config.Services;
import com.suam.dto.ListQuery;
import com.suam.dto.ProductFilter;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.service.InventoryService;
import com.suam.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * <pre>
 *   GET  /inventory?filter=all|in|low|out|attention&q=&category=   stock levels (everyone)
 *   GET  /inventory/movements?type=&product=&from=&to=              movement history (everyone)
 *   GET  /inventory/adjust?product=ID      POST                     stock adjustment (Admin)
 * </pre>
 */
@WebServlet(urlPatterns = {"/inventory", "/inventory/*"})
public class InventoryServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String[] p = parts(req);
        if (p.length == 0) {
            stock(req, res);
        } else if (p.length == 1 && p[0].equals("movements")) {
            movements(req, res);
        } else if (p.length == 1 && p[0].equals("adjust")) {
            requireAdmin(req);
            showAdjust(req, res);
        } else {
            throw new NotFoundException(req.getPathInfo());
        }
    }

    private void stock(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String filter = req.getParameter("filter") != null ? req.getParameter("filter") : req.getParameter("status");
        String sort = req.getParameter("sort") == null ? "stock" : req.getParameter("sort");
        ProductFilter f = ProductFilter.from(req.getParameter("q"), req.getParameter("category"),
                filter == null ? "all" : filter, sort, req.getParameter("page"));
        req.setAttribute("filter", f);
        req.setAttribute("result", Services.products().search(f));
        req.setAttribute("counts", Services.products().statusCounts());
        req.setAttribute("categories", Services.products().allCategories());
        page(req, "inventory", "Inventory", "Stock levels & movements");
        render(req, res, "inventory/stock");
    }

    private void movements(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        ListQuery q = ListQuery.of(null, first(req, "type", "status"), InventoryService.TYPES, "all",
                req.getParameter("from"), req.getParameter("to"), first(req, "product", "ref"),
                req.getParameter("page"), InventoryService.PAGE_SIZE);
        req.setAttribute("query", q);
        req.setAttribute("result", Services.inventory().movements(q));
        if (q.getRefId() != null) {
            try {
                req.setAttribute("product", Services.products().get(q.getRefId()));
            } catch (NotFoundException ignored) {
                // unknown product id: just show no name
            }
        }
        page(req, "inventory", "Stock Movements", "Every change to stock, newest first");
        render(req, res, "inventory/movements");
    }

    private void showAdjust(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String pid = req.getParameter("product");
        if (pid != null && !pid.isBlank()) {
            req.setAttribute("product", Services.products().get(parseId(pid)));
        }
        req.setAttribute("products", Services.products().options());
        req.setAttribute("reasons", InventoryService.REASONS);
        page(req, "inventory", "Adjust Stock", "Record a count, damage, loss or found stock");
        render(req, res, "inventory/adjust");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String[] p = parts(req);
        if (p.length != 1 || !p[0].equals("adjust")) {
            throw new NotFoundException(req.getPathInfo());
        }
        requireAdmin(req);
        String pid = req.getParameter("product");
        try {
            long productId = parseId(pid);
            int now = Services.inventory().adjust(currentUser(req), productId, req.getParameter("mode"),
                    req.getParameter("quantity"), req.getParameter("reason"), req.getParameter("note"), clientIp(req));
            Flash.set(req, "Stock updated. New level: " + now + ".");
            redirect(req, res, "/products/" + productId);
        } catch (ValidationException | NotFoundException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("error", e instanceof NotFoundException ? "Choose a product." : e.getMessage());
            showAdjust(req, res);
        }
    }
}
