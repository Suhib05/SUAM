package com.suam.service;

import com.suam.config.Tx;
import com.suam.dao.AuditLogDao;
import com.suam.dao.CustomerDao;
import com.suam.dao.InventoryDao;
import com.suam.dao.SaleDao;
import com.suam.dao.SaleDao.LockedProduct;
import com.suam.dto.Cart;
import com.suam.dto.ListQuery;
import com.suam.dto.PageResult;
import com.suam.dto.SaleDetail;
import com.suam.dto.SaleLine;
import com.suam.dto.SaleRow;
import com.suam.dto.SessionUser;
import com.suam.exception.ForbiddenException;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.util.Validator;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Checkout (FR-005) and sales history / cancellation (FR-006).
 *
 * Checkout is one database transaction: lock every product in the cart, re-check price,
 * active flag and stock, write the sale and its lines, deduct stock, and append SALE
 * movements. If anything fails, nothing is saved.
 */
public class SaleService {

    public static final int PAGE_SIZE = 15;
    public static final Set<String> STATUSES = Set.of("all", "completed", "cancelled");

    private final SaleDao sales;
    private final CustomerDao customers;
    private final InventoryDao inventory;
    private final AuditLogDao audit;
    private final ZoneId zone;
    private final String currency;

    public SaleService(SaleDao sales, CustomerDao customers, InventoryDao inventory, AuditLogDao audit,
                       ZoneId zone, String currency) {
        this.sales = sales;
        this.customers = customers;
        this.inventory = inventory;
        this.audit = audit;
        this.zone = zone;
        this.currency = currency;
    }

    // ------------------------------------------------------------------ cart

    public List<SaleLine> cartLines(Cart cart) {
        Map<Long, Integer> lines = cart.getLines();
        return sales.cartLines(lines.keySet(), lines);
    }

    public static BigDecimal total(List<SaleLine> lines) {
        return lines.stream().map(SaleLine::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ------------------------------------------------------------------ checkout

    public long checkout(SessionUser user, Cart cart, String ip) {
        Map<Long, Integer> wanted = cart.getLines();
        if (wanted.isEmpty()) {
            throw new ValidationException("The cart is empty.");
        }
        Long customerId = cart.getCustomerId();
        if (customerId != null && customers.findById(customerId, zone).isEmpty()) {
            throw new ValidationException("That customer no longer exists. Choose another or use walk-in.");
        }
        String notes = Validator.trimToNull(cart.getNotes());
        if (notes != null && notes.length() > 255) {
            throw new ValidationException("Notes must be at most 255 characters.");
        }

        long saleId = Tx.run(c -> {
            List<LockedProduct> locked = sales.lockProducts(c, new TreeSet<>(wanted.keySet()));
            List<String> problems = new ArrayList<>();
            BigDecimal total = BigDecimal.ZERO;
            for (Long id : wanted.keySet()) {
                LockedProduct p = locked.stream().filter(l -> l.id() == id).findFirst().orElse(null);
                int qty = wanted.get(id);
                if (p == null || !p.active()) {
                    problems.add((p == null ? "A product" : p.name()) + " is no longer for sale");
                } else if (p.stock() < qty) {
                    problems.add(p.stock() == 0 ? p.name() + " is out of stock"
                            : "Only " + p.stock() + " left of " + p.name());
                } else {
                    total = total.add(p.price().multiply(BigDecimal.valueOf(qty)));
                }
            }
            if (!problems.isEmpty()) {
                throw new ValidationException(String.join(" · ", problems) + ". Update the cart and try again.");
            }

            long id = sales.insertSale(c, customerId, user.getId(), total, currency, cart.getPaymentMethod(), notes);
            for (LockedProduct p : locked) {
                int qty = wanted.get(p.id());
                sales.insertLine(c, id, p.id(), qty, p.price());
                sales.setStock(c, p.id(), p.stock() - qty);
                inventory.insertMovement(c, p.id(), "SALE", -qty, p.stock(), "SALE", id, user.getId(), null);
            }
            return id;
        });

        audit.log(user.getId(), "SALE_COMPLETED", "SALE", saleId, cart.getUnits() + " units", ip);
        cart.clear();
        return saleId;
    }

    // ------------------------------------------------------------------ history

    public PageResult<SaleRow> search(ListQuery q) {
        SaleDao.Where w = sales.where(q, zone);
        long total = sales.count(w);
        return new PageResult<>(sales.search(w, zone, q.getPageSize(), q.getOffset()), total, q.getPage(), q.getPageSize());
    }

    /** {revenue, completed count} for the current filters. */
    public Object[] summary(ListQuery q) {
        return sales.summary(sales.where(q, zone));
    }

    public SaleDetail get(long id) {
        return sales.detail(id, zone).orElseThrow(() -> new NotFoundException("Sale " + id));
    }

    // ------------------------------------------------------------------ cancellation

    /** Admin only. Returns stock, appends SALE_REVERSAL movements, keeps the sale for history. */
    public void cancel(SessionUser user, long saleId, String rawReason, String ip) {
        if (user == null || !user.isAdmin()) {
            throw new ForbiddenException("Only an Admin can cancel a sale");
        }
        String reason = Validator.requireText(rawReason, "Reason", 150);
        Tx.run(c -> {
            String status = sales.lockSaleStatus(c, saleId).orElseThrow(() -> new NotFoundException("Sale " + saleId));
            if (!"COMPLETED".equals(status)) {
                throw new ValidationException("This sale was already cancelled.");
            }
            for (long[] line : sales.lines(c, saleId)) {
                long productId = line[0];
                int qty = (int) line[1];
                int current = sales.lockStock(c, productId);
                sales.setStock(c, productId, current + qty);
                inventory.insertMovement(c, productId, "SALE_REVERSAL", qty, current, "SALE", saleId, user.getId(),
                        "Cancelled sale");
            }
            sales.markCancelled(c, saleId, user.getId(), reason);
            return null;
        });
        audit.log(user.getId(), "SALE_CANCELLED", "SALE", saleId, reason, ip);
    }
}
