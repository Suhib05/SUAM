package com.suam.controller;

import com.suam.config.Services;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.model.Supplier;
import com.suam.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Suppliers (Admin only — route filter + SupplierService both check). */
@WebServlet(urlPatterns = {"/suppliers", "/suppliers/*"})
public class SupplierServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        requireAdmin(req);
        String[] p = parts(req);
        if (p.length == 0) {
            String status = req.getParameter("status") == null ? "active" : req.getParameter("status");
            String q = req.getParameter("q");
            req.setAttribute("status", status);
            req.setAttribute("q", q);
            req.setAttribute("suppliers", Services.suppliers().search(currentUser(req),
                    q == null || q.isBlank() ? null : q.strip(), status));
            req.setAttribute("counts", Services.suppliers().counts());
            page(req, "suppliers", "Suppliers", "Who you buy from");
            render(req, res, "suppliers/list");
        } else if (p.length == 1 && p[0].equals("new")) {
            form(req, res, new Supplier(), false);
        } else if (p.length == 1) {
            long id = parseId(p[0]);
            Supplier s = Services.suppliers().get(currentUser(req), id);
            req.setAttribute("supplier", s);
            req.setAttribute("orders", Services.purchaseOrders().search(currentUser(req), "all", id, null));
            page(req, "suppliers", s.getCompanyName(), "Supplier");
            render(req, res, "suppliers/detail");
        } else if (p.length == 2 && p[1].equals("edit")) {
            form(req, res, Services.suppliers().get(currentUser(req), parseId(p[0])), true);
        } else {
            throw new NotFoundException(req.getPathInfo());
        }
    }

    private void form(HttpServletRequest req, HttpServletResponse res, Supplier s, boolean editing)
            throws ServletException, IOException {
        req.setAttribute("supplier", s);
        req.setAttribute("editing", editing);
        page(req, "suppliers", editing ? "Edit Supplier" : "New Supplier", editing ? s.getCompanyName() : "Add a supplier");
        render(req, res, "suppliers/form");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        requireAdmin(req);
        String[] p = parts(req);
        if (p.length == 2 && (p[1].equals("activate") || p[1].equals("deactivate"))) {
            long id = parseId(p[0]);
            try {
                Services.suppliers().setActive(currentUser(req), id, p[1].equals("activate"), clientIp(req));
                Flash.set(req, p[1].equals("activate") ? "Supplier reactivated." : "Supplier deactivated. Their order history is kept.");
            } catch (ValidationException e) {
                Flash.error(req, e.getMessage());
            }
            redirect(req, res, "/suppliers/" + id);
            return;
        }
        boolean creating = p.length == 1 && p[0].equals("new");
        boolean editing = p.length == 2 && p[1].equals("edit");
        if (!creating && !editing) throw new NotFoundException(req.getPathInfo());
        Supplier f = new Supplier();
        f.setCompanyName(req.getParameter("companyName"));
        f.setContactName(req.getParameter("contactName"));
        f.setEmail(req.getParameter("email"));
        f.setPhone(req.getParameter("phone"));
        f.setAddress(req.getParameter("address"));
        try {
            long id;
            if (creating) {
                id = Services.suppliers().create(currentUser(req), f, clientIp(req));
                Flash.set(req, "Supplier added.");
            } else {
                id = parseId(p[0]);
                Services.suppliers().update(currentUser(req), id, f, clientIp(req));
                Flash.set(req, "Supplier saved.");
            }
            redirect(req, res, "/suppliers/" + id);
        } catch (ValidationException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            if (editing) f.setId(parseId(p[0]));
            f.setActive(true);
            req.setAttribute("error", e.getMessage());
            form(req, res, f, editing);
        }
    }
}
