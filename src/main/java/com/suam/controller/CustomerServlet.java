package com.suam.controller;

import com.suam.config.Services;
import com.suam.dto.ListQuery;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.model.Customer;
import com.suam.service.CustomerService;
import com.suam.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Customers: everyone signed in can list, add and edit (FR-008). */
@WebServlet(urlPatterns = {"/customers", "/customers/*"})
public class CustomerServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String[] p = parts(req);
        if (p.length == 0) {
            ListQuery q = ListQuery.of(req.getParameter("q"), first(req, "sort", "status"), CustomerService.SORTS, "name",
                    null, null, null, req.getParameter("page"), CustomerService.PAGE_SIZE);
            req.setAttribute("query", q);
            req.setAttribute("result", Services.customers().search(q));
            page(req, "customers", "Customers", "Directory & purchase history");
            render(req, res, "customers/list");
        } else if (p.length == 1 && p[0].equals("new")) {
            form(req, res, new Customer(), false);
        } else if (p.length == 1) {
            long id = parseId(p[0]);
            Customer c = Services.customers().get(id);
            req.setAttribute("customer", c);
            req.setAttribute("purchases", Services.customers().purchases(id));
            page(req, "customers", c.getFullName(), "Customer");
            render(req, res, "customers/detail");
        } else if (p.length == 2 && p[1].equals("edit")) {
            form(req, res, Services.customers().get(parseId(p[0])), true);
        } else {
            throw new NotFoundException(req.getPathInfo());
        }
    }

    private void form(HttpServletRequest req, HttpServletResponse res, Customer c, boolean editing)
            throws ServletException, IOException {
        req.setAttribute("customer", c);
        req.setAttribute("editing", editing);
        page(req, "customers", editing ? "Edit Customer" : "New Customer", editing ? c.getFullName() : "Add someone to the directory");
        render(req, res, "customers/form");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String[] p = parts(req);
        boolean creating = p.length == 1 && p[0].equals("new");
        boolean editing = p.length == 2 && p[1].equals("edit");
        if (!creating && !editing) throw new NotFoundException(req.getPathInfo());
        String name = req.getParameter("fullName");
        String email = req.getParameter("email");
        String phone = req.getParameter("phone");
        try {
            long id;
            if (creating) {
                id = Services.customers().create(currentUser(req), name, email, phone, clientIp(req));
                Flash.set(req, "Customer added.");
            } else {
                id = parseId(p[0]);
                Services.customers().update(currentUser(req), id, name, email, phone, clientIp(req));
                Flash.set(req, "Customer saved.");
            }
            redirect(req, res, "/customers/" + id);
        } catch (ValidationException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            Customer c = new Customer();
            if (editing) c.setId(parseId(p[0]));
            c.setFullName(name);
            c.setEmail(email);
            c.setPhone(phone);
            req.setAttribute("error", e.getMessage());
            form(req, res, c, editing);
        }
    }
}
