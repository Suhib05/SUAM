package com.suam.controller;

import com.suam.config.Services;
import com.suam.dto.ProductFilter;
import com.suam.dto.ProductForm;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.model.Product;
import com.suam.service.ProductService;
import com.suam.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Products & categories.
 *
 * <pre>
 *   GET  /products                          list (search, filter, sort, page)
 *   GET  /products/new        POST          create              (Admin)
 *   GET  /products/{id}                     detail + stock history
 *   GET  /products/{id}/edit  POST          edit                (Admin)
 *   POST /products/{id}/deactivate|activate                     (Admin)
 *   GET  /products/categories POST          list / create       (create: Admin)
 *   POST /products/categories/{id}          rename              (Admin)
 *   POST /products/categories/{id}/deactivate|activate          (Admin)
 * </pre>
 */
@WebServlet(urlPatterns = {"/products", "/products/*"})
public class ProductServlet extends BaseServlet {

    private ProductService service() {
        return Services.products();
    }

    // ================================================================== GET

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String[] parts = segments(req);
        req.setAttribute("activeNav", "products");

        if (parts.length == 0) {
            list(req, res);
        } else if (parts[0].equals("new") && parts.length == 1) {
            requireAdmin(req);
            showForm(req, res, ProductForm.of("", "", "", "", "", "0", "5"), null);
        } else if (parts[0].equals("categories") && parts.length == 1) {
            showCategories(req, res);
        } else if (parts.length == 1) {
            detail(req, res, parseId(parts[0]));
        } else if (parts.length == 2 && parts[1].equals("edit")) {
            requireAdmin(req);
            Product p = service().get(parseId(parts[0]));
            req.setAttribute("product", p);
            showForm(req, res, ProductForm.of(p), p);
        } else {
            throw new NotFoundException(req.getPathInfo());
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        ProductFilter f = ProductFilter.from(req.getParameter("q"), req.getParameter("category"),
                req.getParameter("status"), req.getParameter("sort"), req.getParameter("page"));
        req.setAttribute("filter", f);
        req.setAttribute("result", service().search(f));
        req.setAttribute("counts", service().statusCounts());
        req.setAttribute("categories", service().allCategories());
        req.setAttribute("pageTitle", "Products");
        req.setAttribute("pageSubtitle", "Catalog & categories");
        render(req, res, "products/list");
    }

    private void detail(HttpServletRequest req, HttpServletResponse res, long id) throws ServletException, IOException {
        Product p = service().get(id);
        long[] sold = service().salesLast30Days(id);
        req.setAttribute("product", p);
        req.setAttribute("movements", service().history(id));
        req.setAttribute("unitsSold30", sold[0]);
        req.setAttribute("salesCount30", sold[1]);
        req.setAttribute("pageTitle", p.getName());
        req.setAttribute("pageSubtitle", "Product details");
        render(req, res, "products/detail");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse res, ProductForm form, Product existing)
            throws ServletException, IOException {
        req.setAttribute("form", form);
        req.setAttribute("categories", service().activeCategories());
        req.setAttribute("editing", existing != null);
        req.setAttribute("pageTitle", existing == null ? "Add Product" : "Edit Product");
        req.setAttribute("pageSubtitle", existing == null ? "New catalog item" : existing.getSku());
        render(req, res, "products/form");
    }

    private void showCategories(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("categoryList", service().allCategories());
        req.setAttribute("pageTitle", "Categories");
        req.setAttribute("pageSubtitle", "Group your catalog");
        render(req, res, "products/categories");
    }

    // ================================================================== POST

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String[] parts = segments(req);
        req.setAttribute("activeNav", "products");
        requireAdmin(req);                       // every product/category write is Admin-only
        String ip = clientIp(req);
        var user = currentUser(req);

        if (parts.length == 1 && parts[0].equals("new")) {
            ProductForm form = ProductForm.from(req);
            try {
                long id = service().create(user, form, ip);
                Flash.set(req, "Product created.");
                redirect(req, res, "/products/" + id);
            } catch (ValidationException e) {
                formErrors(req, res, e, form, null);
            }
            return;
        }

        if (parts.length >= 1 && parts[0].equals("categories")) {
            categoryPost(req, res, parts, user, ip);
            return;
        }

        if (parts.length == 2) {
            long id = parseId(parts[0]);
            switch (parts[1]) {
                case "edit" -> {
                    ProductForm form = ProductForm.from(req);
                    try {
                        service().update(user, id, form, ip);
                        Flash.set(req, "Changes saved.");
                        redirect(req, res, "/products/" + id);
                    } catch (ValidationException e) {
                        formErrors(req, res, e, form, service().get(id));
                    }
                }
                case "deactivate", "activate" -> {
                    boolean activate = parts[1].equals("activate");
                    try {
                        service().setActive(user, id, activate, ip);
                        Flash.set(req, activate ? "Product reactivated." : "Product deactivated. Its sales history is kept.");
                    } catch (ValidationException e) {
                        Flash.error(req, e.getMessage());
                    }
                    redirect(req, res, "/products/" + id);
                }
                default -> throw new NotFoundException(req.getPathInfo());
            }
            return;
        }
        throw new NotFoundException(req.getPathInfo());
    }

    private void categoryPost(HttpServletRequest req, HttpServletResponse res, String[] parts,
                              com.suam.dto.SessionUser user, String ip) throws ServletException, IOException {
        try {
            if (parts.length == 1) {
                service().createCategory(user, req.getParameter("name"), req.getParameter("description"), ip);
                Flash.set(req, "Category added.");
            } else if (parts.length == 2) {
                service().updateCategory(user, parseId(parts[1]), req.getParameter("name"), req.getParameter("description"), ip);
                Flash.set(req, "Category saved.");
            } else if (parts.length == 3 && (parts[2].equals("activate") || parts[2].equals("deactivate"))) {
                boolean activate = parts[2].equals("activate");
                service().setCategoryActive(user, parseId(parts[1]), activate, ip);
                Flash.set(req, activate ? "Category reactivated." : "Category deactivated.");
            } else {
                throw new NotFoundException(req.getPathInfo());
            }
            redirect(req, res, "/products/categories");
        } catch (ValidationException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("error", e.getFieldErrors().isEmpty() ? e.getMessage() : e.getFieldErrors().values().iterator().next());
            req.setAttribute("editingCategoryId", parts.length >= 2 ? parts[1] : "new");
            req.setAttribute("typedName", req.getParameter("name"));
            req.setAttribute("typedDescription", req.getParameter("description"));
            showCategories(req, res);
        }
    }

    private void formErrors(HttpServletRequest req, HttpServletResponse res, ValidationException e,
                            ProductForm form, Product existing) throws ServletException, IOException {
        res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        req.setAttribute("errors", e.getFieldErrors());
        req.setAttribute("error", e.getMessage());
        if (existing != null) {
            req.setAttribute("product", existing);
        }
        showForm(req, res, form, existing);
    }

    /** "/12/edit" → ["12", "edit"]; null or "/" → []. */
    static String[] segments(HttpServletRequest req) {
        String info = req.getPathInfo();
        if (info == null || info.equals("/")) {
            return new String[0];
        }
        String trimmed = info.startsWith("/") ? info.substring(1) : info;
        if (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed.isEmpty() ? new String[0] : trimmed.split("/");
    }
}
