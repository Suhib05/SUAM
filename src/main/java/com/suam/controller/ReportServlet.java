package com.suam.controller;

import com.suam.config.Services;
import com.suam.dto.ReportRange;
import com.suam.dto.SessionUser;
import com.suam.exception.NotFoundException;
import com.suam.service.ReportService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Reports and CSV exports (Admin only). */
@WebServlet(urlPatterns = {"/reports", "/reports/*"})
public class ReportServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        requireAdmin(req);
        ReportService s = Services.reports();
        SessionUser u = currentUser(req);
        ReportRange r = ReportRange.of(req.getParameter("range"), req.getParameter("from"), req.getParameter("to"), s.today());
        String[] p = parts(req);
        if (p.length == 1) {
            String stamp = r.getFrom() + "_to_" + r.getTo();
            switch (p[0]) {
                case "sales.csv" -> sendCsv(res, "suam-sales_" + stamp + ".csv", s.salesCsv(u, r, clientIp(req)));
                case "best-sellers.csv" -> sendCsv(res, "suam-best-sellers_" + stamp + ".csv", s.bestSellersCsv(u, r, clientIp(req)));
                case "inventory.csv" -> sendCsv(res, "suam-inventory_" + s.today() + ".csv", s.inventoryCsv(u, clientIp(req)));
                default -> throw new NotFoundException(p[0]);
            }
            return;
        }
        if (p.length > 1) throw new NotFoundException(req.getPathInfo());
        String tab = "inventory".equals(req.getParameter("tab")) ? "inventory" : "sales";
        req.setAttribute("tab", tab);
        req.setAttribute("range", r);
        if (tab.equals("sales")) {
            req.setAttribute("summary", s.summary(u, r));
            req.setAttribute("bars", s.chart(u, r));
            req.setAttribute("best", s.bestSellers(u, r));
            req.setAttribute("byCategory", s.byCategory(u, r));
            req.setAttribute("byPayment", s.byPayment(u, r));
            req.setAttribute("byStaff", s.byStaff(u, r));
        } else {
            req.setAttribute("inventory", s.inventoryByCategory(u));
            req.setAttribute("counts", Services.products().statusCounts());
        }
        page(req, "reports", "Reports", r.getLabel());
        render(req, res, "reports/index");
    }
}
