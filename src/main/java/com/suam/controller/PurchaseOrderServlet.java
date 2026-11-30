package com.suam.controller;

import com.suam.config.Services;
import com.suam.dto.SessionUser;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.model.PurchaseOrder;
import com.suam.service.PurchaseOrderService;
import com.suam.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Purchase orders (Admin only).
 * <pre>
 *   GET  /purchase-orders?status=&q=           GET/POST /purchase-orders/new
 *   GET  /purchase-orders/{id}
 *   POST /purchase-orders/{id}/header | lines | lines/{lineId}/remove | order | cancel | receive
 * </pre>
 */
@WebServlet(urlPatterns = {"/purchase-orders", "/purchase-orders/*"})
public class PurchaseOrderServlet extends BaseServlet {

    private static PurchaseOrderService service() {
        return Services.purchaseOrders();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        requireAdmin(req);
        String[] p = parts(req);
        SessionUser u = currentUser(req);
        if (p.length == 0) {
            String status = req.getParameter("status") == null ? "open" : req.getParameter("status");
            String q = req.getParameter("q");
            req.setAttribute("status", status);
            req.setAttribute("q", q);
            req.setAttribute("orders", service().search(u, status, null, q == null || q.isBlank() ? null : q.strip()));
            req.setAttribute("counts", service().counts());
            page(req, "purchase-orders", "Purchase Orders", "Order stock and record deliveries");
            render(req, res, "purchase-orders/list");
        } else if (p.length == 1 && p[0].equals("new")) {
            req.setAttribute("suppliers", Services.suppliers().active());
            req.setAttribute("selectedSupplier", req.getParameter("supplier"));
            page(req, "purchase-orders", "New Purchase Order", "Step 1 — choose the supplier");
            render(req, res, "purchase-orders/new");
        } else if (p.length == 1) {
            show(req, res, service().get(u, parseId(p[0])));
        } else {
            throw new NotFoundException(req.getPathInfo());
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse res, PurchaseOrder po) throws ServletException, IOException {
        req.setAttribute("po", po);
        if (po.isDraft()) {
            req.setAttribute("products", Services.products().options());
            req.setAttribute("suppliers", Services.suppliers().active());
        }
        page(req, "purchase-orders", po.getNumber(), po.getSupplierName());
        render(req, res, "purchase-orders/detail");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        requireAdmin(req);
        String[] p = parts(req);
        SessionUser u = currentUser(req);
        String ip = clientIp(req);

        if (p.length == 1 && p[0].equals("new")) {
            try {
                long id = service().create(u, req.getParameter("supplier"), req.getParameter("expected"),
                        req.getParameter("notes"), ip);
                Flash.set(req, "Draft created. Now add the products you're ordering.");
                redirect(req, res, "/purchase-orders/" + id);
            } catch (ValidationException e) {
                Flash.error(req, e.getMessage());
                redirect(req, res, "/purchase-orders/new");
            }
            return;
        }
        if (p.length < 2) throw new NotFoundException(req.getPathInfo());
        long id = parseId(p[0]);
        try {
            switch (p[1]) {
                case "header" -> {
                    service().updateHeader(u, id, req.getParameter("supplier"), req.getParameter("expected"),
                            req.getParameter("notes"), ip);
                    Flash.set(req, "Order details saved.");
                }
                case "lines" -> {
                    if (p.length == 4 && p[3].equals("remove")) {
                        service().removeLine(u, id, parseId(p[2]), ip);
                        Flash.set(req, "Line removed.");
                    } else if (p.length == 2) {
                        service().addLine(u, id, req.getParameter("product"), req.getParameter("quantity"),
                                req.getParameter("cost"), ip);
                        Flash.set(req, "Product added to the order.");
                    } else {
                        throw new NotFoundException(req.getPathInfo());
                    }
                }
                case "order" -> {
                    service().markOrdered(u, id, ip);
                    Flash.set(req, "Order placed. Record deliveries here as they arrive.");
                }
                case "cancel" -> {
                    service().cancel(u, id, ip);
                    Flash.set(req, "Purchase order cancelled.");
                }
                case "receive" -> {
                    Map<Long, String> qty = new HashMap<>();
                    req.getParameterMap().forEach((k, v) -> {
                        if (k.startsWith("recv_") && v.length > 0) {
                            try {
                                qty.put(Long.parseLong(k.substring(5)), v[0]);
                            } catch (NumberFormatException ignored) {
                                // ignore malformed field names
                            }
                        }
                    });
                    int units = service().receive(u, id, qty, req.getParameter("notes"), ip);
                    Flash.set(req, units + " unit" + (units == 1 ? "" : "s") + " received and added to stock.");
                }
                default -> throw new NotFoundException(p[1]);
            }
        } catch (ValidationException e) {
            Flash.error(req, e.getMessage());
        }
        redirect(req, res, "/purchase-orders/" + id);
    }
}
