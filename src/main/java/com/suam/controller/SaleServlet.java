package com.suam.controller;

import com.suam.config.Services;
import com.suam.dto.Cart;
import com.suam.dto.ListQuery;
import com.suam.dto.SaleLine;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.model.Product;
import com.suam.service.SaleService;
import com.suam.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Sales & checkout.
 * <pre>
 *   GET  /sales?q=&status=&from=&to=&customer=     history
 *   GET  /sales/new?q=&cq=                          checkout screen (cart in the session)
 *   POST /sales/cart/add|update|remove|clear|customer|checkout
 *   GET  /sales/{id}            GET /sales/{id}/receipt         detail / printable receipt
 *   POST /sales/{id}/cancel                                       Admin only
 * </pre>
 */
@WebServlet(urlPatterns = {"/sales", "/sales/*"})
public class SaleServlet extends BaseServlet {

    private static SaleService service() {
        return Services.sales();
    }

    static Cart cart(HttpServletRequest req) {
        HttpSession s = req.getSession();
        Cart cart = (Cart) s.getAttribute(Cart.SESSION_KEY);
        if (cart == null) {
            cart = new Cart();
            s.setAttribute(Cart.SESSION_KEY, cart);
        }
        return cart;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String[] p = parts(req);
        if (p.length == 0) {
            history(req, res);
        } else if (p.length == 1 && p[0].equals("new")) {
            checkoutPage(req, res);
        } else if (p.length == 1) {
            req.setAttribute("sale", service().get(parseId(p[0])));
            req.setAttribute("justCompleted", req.getParameter("done") != null);
            page(req, "sales", "Sale S-" + p[0], "Sale details");
            render(req, res, "sales/detail");
        } else if (p.length == 2 && p[1].equals("receipt")) {
            req.setAttribute("sale", service().get(parseId(p[0])));
            req.setAttribute("business", Services.settings().business());
            render(req, res, "sales/receipt");
        } else {
            throw new NotFoundException(req.getPathInfo());
        }
    }

    private void history(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String date = req.getParameter("date");                 // dashboard links: ?date=YYYY-MM-DD
        String from = date != null ? date : req.getParameter("from");
        String to = date != null ? date : req.getParameter("to");
        ListQuery q = ListQuery.of(req.getParameter("q"), req.getParameter("status"), SaleService.STATUSES, "all",
                from, to, first(req, "customer", "ref"), req.getParameter("page"), SaleService.PAGE_SIZE);
        req.setAttribute("query", q);
        req.setAttribute("result", service().search(q));
        req.setAttribute("summary", service().summary(q));
        if (q.getRefId() != null) {
            try {
                req.setAttribute("customer", Services.customers().get(q.getRefId()));
            } catch (NotFoundException ignored) {
                // stale link
            }
        }
        page(req, "sales", "Sales", "History, receipts & cancellations");
        render(req, res, "sales/list");
    }

    private void checkoutPage(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Cart cart = cart(req);
        List<SaleLine> lines = service().cartLines(cart);
        req.setAttribute("cart", cart);
        req.setAttribute("lines", lines);
        req.setAttribute("cartTotal", SaleService.total(lines));
        req.setAttribute("cartHasProblems", lines.stream().anyMatch(l -> l.getProblem() != null));
        String q = req.getParameter("q");
        req.setAttribute("q", q);
        req.setAttribute("productResults", Services.products().quickFind(q));
        String cq = req.getParameter("cq");
        req.setAttribute("cq", cq);
        if (cq != null && !cq.isBlank()) {
            req.setAttribute("customerResults", Services.customers().quickSearch(cq));
        }
        if (cart.getCustomerId() != null) {
            try {
                req.setAttribute("customer", Services.customers().get(cart.getCustomerId()));
            } catch (NotFoundException e) {
                cart.setCustomerId(null);
            }
        }
        page(req, "sales", "New Sale", "Scan or search, then complete the sale");
        render(req, res, "sales/checkout");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String[] p = parts(req);
        if (p.length == 2 && p[0].equals("cart")) {
            cartAction(req, res, p[1]);
        } else if (p.length == 2 && p[1].equals("cancel")) {
            requireAdmin(req);
            long id = parseId(p[0]);
            try {
                service().cancel(currentUser(req), id, req.getParameter("reason"), clientIp(req));
                Flash.set(req, "Sale cancelled. Stock was returned to inventory.");
            } catch (ValidationException e) {
                Flash.error(req, e.getMessage());
            }
            redirect(req, res, "/sales/" + id);
        } else {
            throw new NotFoundException(req.getPathInfo());
        }
    }

    private void cartAction(HttpServletRequest req, HttpServletResponse res, String action) throws IOException {
        Cart cart = cart(req);
        String back = "/sales/new";
        try {
            switch (action) {
                case "add" -> {
                    // Either a product id (from search results) or a typed / scanned SKU.
                    String pid = req.getParameter("product");
                    int qty = parseQty(req.getParameter("qty"));
                    Product product;
                    if (pid != null && !pid.isBlank()) {
                        product = Services.products().get(parseId(pid));
                    } else {
                        String sku = req.getParameter("sku");
                        Optional<Product> found = Services.products().findBySku(sku);
                        if (found.isEmpty()) {
                            String term = sku == null ? "" : sku.strip();
                            redirect(req, res, back + "?q=" + java.net.URLEncoder.encode(term, java.nio.charset.StandardCharsets.UTF_8));
                            return;
                        }
                        product = found.get();
                    }
                    if (!product.isActive()) throw new ValidationException(product.getName() + " is not for sale.");
                    if (product.getStockQuantity() == 0) throw new ValidationException(product.getName() + " is out of stock.");
                    if (!cart.add(product.getId(), qty)) throw new ValidationException("The cart is full (" + Cart.MAX_LINES + " products).");
                    Flash.set(req, "Added " + product.getName() + ".");
                }
                case "update" -> {
                    for (Long id : cart.getLines().keySet()) {
                        String raw = req.getParameter("qty_" + id);
                        if (raw != null) cart.set(id, parseQtyAllowZero(raw));
                    }
                    String remove = req.getParameter("remove");
                    if (remove != null) cart.remove(parseId(remove));
                    cart.setPaymentMethod(req.getParameter("payment"));
                    String notes = req.getParameter("notes");
                    cart.setNotes(notes == null ? null : notes.length() > 255 ? notes.substring(0, 255) : notes);
                    if ("checkout".equals(req.getParameter("go"))) {
                        long saleId = service().checkout(currentUser(req), cart, clientIp(req));
                        redirect(req, res, "/sales/" + saleId + "?done");
                        return;
                    }
                }
                case "clear" -> cart.clear();
                case "customer" -> {
                    String cid = req.getParameter("customer");
                    if (cid == null || cid.isBlank() || cid.equals("walkin")) {
                        cart.setCustomerId(null);
                    } else {
                        cart.setCustomerId(Services.customers().get(parseId(cid)).getId());
                    }
                }
                case "new-customer" -> {
                    long id = Services.customers().create(currentUser(req), req.getParameter("fullName"),
                            req.getParameter("email"), req.getParameter("phone"), clientIp(req));
                    cart.setCustomerId(id);
                    Flash.set(req, "Customer added to this sale.");
                }
                default -> throw new NotFoundException(action);
            }
        } catch (ValidationException e) {
            Flash.error(req, e.getMessage());
        }
        redirect(req, res, back);
    }

    private static int parseQty(String raw) {
        try {
            int q = raw == null || raw.isBlank() ? 1 : Integer.parseInt(raw.strip());
            if (q < 1 || q > Cart.MAX_QTY) throw new NumberFormatException();
            return q;
        } catch (NumberFormatException e) {
            throw new ValidationException("Quantity must be between 1 and " + Cart.MAX_QTY + ".");
        }
    }

    private static int parseQtyAllowZero(String raw) {
        try {
            int q = Integer.parseInt(raw.strip());
            if (q < 0 || q > Cart.MAX_QTY) throw new NumberFormatException();
            return q;
        } catch (NumberFormatException e) {
            throw new ValidationException("Quantities must be whole numbers between 0 and " + Cart.MAX_QTY + ".");
        }
    }
}
