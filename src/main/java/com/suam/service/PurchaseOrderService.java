package com.suam.service;

import com.suam.config.Tx;
import com.suam.dao.AuditLogDao;
import com.suam.dao.InventoryDao;
import com.suam.dao.ProductDao;
import com.suam.dao.PurchaseOrderDao;
import com.suam.dao.SupplierDao;
import com.suam.dto.SessionUser;
import com.suam.exception.ForbiddenException;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.model.Product;
import com.suam.model.PurchaseOrder;
import com.suam.model.Supplier;
import com.suam.util.Validator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Purchase orders (FR-010, Admin only): DRAFT → ORDERED → PARTIALLY_RECEIVED → RECEIVED, or CANCELLED.
 * Only units actually received add stock — each delivery is one transaction that records the
 * receipt, updates the order lines, increases stock and appends STOCK_IN movements.
 */
public class PurchaseOrderService {

    public static final Set<String> STATUSES =
            Set.of("open", "all", "DRAFT", "ORDERED", "PARTIALLY_RECEIVED", "RECEIVED", "CANCELLED");

    private final PurchaseOrderDao dao;
    private final SupplierDao suppliers;
    private final ProductDao products;
    private final InventoryDao inventory;
    private final AuditLogDao audit;
    private final ZoneId zone;

    public PurchaseOrderService(PurchaseOrderDao dao, SupplierDao suppliers, ProductDao products,
                                InventoryDao inventory, AuditLogDao audit, ZoneId zone) {
        this.dao = dao;
        this.suppliers = suppliers;
        this.products = products;
        this.inventory = inventory;
        this.audit = audit;
        this.zone = zone;
    }

    public List<PurchaseOrder> search(SessionUser u, String status, Long supplierId, String q) {
        requireAdmin(u);
        return dao.search(STATUSES.contains(status) ? status : "open", supplierId, q, zone);
    }

    public Map<String, Long> counts() {
        return dao.statusCounts();
    }

    public PurchaseOrder get(SessionUser u, long id) {
        requireAdmin(u);
        return dao.find(id, zone).orElseThrow(() -> new NotFoundException("PO " + id));
    }

    public long create(SessionUser u, String supplierRaw, String expectedRaw, String notesRaw, String ip) {
        requireAdmin(u);
        long supplierId = activeSupplier(supplierRaw);
        long id = dao.insert(supplierId, u.getId(), date(expectedRaw), notes(notesRaw));
        audit.log(u.getId(), "PO_CREATED", "PURCHASE_ORDER", id, null, ip);
        return id;
    }

    public void updateHeader(SessionUser u, long id, String supplierRaw, String expectedRaw, String notesRaw, String ip) {
        PurchaseOrder po = get(u, id);
        if (!po.isDraft() && !po.isReceivable()) {
            throw new ValidationException("A " + po.getStatusLabel().toLowerCase() + " order can't be edited.");
        }
        long supplierId = po.isDraft() ? activeSupplier(supplierRaw) : po.getSupplierId();
        dao.updateHeader(id, supplierId, date(expectedRaw), notes(notesRaw));
        audit.log(u.getId(), "PO_UPDATED", "PURCHASE_ORDER", id, null, ip);
    }

    public void addLine(SessionUser u, long id, String productRaw, String qtyRaw, String costRaw, String ip) {
        PurchaseOrder po = get(u, id);
        requireDraft(po);
        long productId = parseLong(productRaw, "Choose a product.");
        Product p = products.findById(productId).filter(Product::isActive)
                .orElseThrow(() -> new ValidationException("Choose an active product."));
        int qty = InventoryService.parseQty(qtyRaw, 1);
        BigDecimal cost = money(costRaw);
        if (!dao.addLine(id, p.getId(), qty, cost)) {
            throw new ValidationException("This order was placed meanwhile — lines can only be changed on drafts.");
        }
        audit.log(u.getId(), "PO_LINE_ADDED", "PURCHASE_ORDER", id, p.getSku() + " ×" + qty, ip);
    }

    public void removeLine(SessionUser u, long id, long lineId, String ip) {
        PurchaseOrder po = get(u, id);
        requireDraft(po);
        if (!dao.removeLine(id, lineId)) {
            throw new ValidationException("That line can't be removed (the order is no longer a draft, or the line is gone).");
        }
        audit.log(u.getId(), "PO_LINE_REMOVED", "PURCHASE_ORDER", id, "line " + lineId, ip);
    }

    public void markOrdered(SessionUser u, long id, String ip) {
        PurchaseOrder po = get(u, id);
        requireDraft(po);
        if (po.getLines().isEmpty()) {
            throw new ValidationException("Add at least one product before placing the order.");
        }
        Supplier s = suppliers.findById(po.getSupplierId()).orElseThrow();
        if (!s.isActive()) {
            throw new ValidationException("The supplier is inactive. Choose another supplier first.");
        }
        if (dao.setStatus(id, "DRAFT", "ORDERED", true) == 1) {
            audit.log(u.getId(), "PO_ORDERED", "PURCHASE_ORDER", id, po.getTotal().toPlainString(), ip);
        }
    }

    public void cancel(SessionUser u, long id, String ip) {
        PurchaseOrder po = get(u, id);
        if (!po.isCancellable()) {
            throw new ValidationException("Orders that have started arriving can't be cancelled.");
        }
        if (dao.setStatus(id, po.getStatus(), "CANCELLED", false) == 1) {
            audit.log(u.getId(), "PO_CANCELLED", "PURCHASE_ORDER", id, null, ip);
        }
    }

    /**
     * Records one delivery. {@code quantities} maps line id → units received now (0 = none).
     * @return units received
     */
    public int receive(SessionUser u, long id, Map<Long, String> quantities, String notesRaw, String ip) {
        requireAdmin(u);
        String notes = notes(notesRaw);
        int[] units = Tx.run(c -> {
            String status = dao.lockStatus(c, id).orElseThrow(() -> new NotFoundException("PO " + id));
            if (!"ORDERED".equals(status) && !"PARTIALLY_RECEIVED".equals(status)) {
                throw new ValidationException("Only ordered purchase orders can be received.");
            }
            List<long[]> lines = dao.lockLines(c, id);
            int total = 0;
            boolean complete = true;
            Long receiptId = null;
            for (long[] line : lines) {
                long lineId = line[0];
                long productId = line[1];
                int outstanding = (int) (line[2] - line[3]);
                int qty = parseReceiveQty(quantities.get(lineId), outstanding);
                if (qty > 0) {
                    if (receiptId == null) receiptId = dao.insertReceipt(c, id, u.getId(), notes);
                    dao.insertReceiptItem(c, receiptId, lineId, qty);
                    int current = inventory.lockProduct(c, productId).map(r -> (Integer) r[1]).orElseThrow();
                    inventory.setStock(c, productId, current + qty);
                    inventory.insertMovement(c, productId, "STOCK_IN", qty, current, "PO_RECEIPT", receiptId, u.getId(),
                            "PO-" + id);
                    total += qty;
                }
                if (qty < outstanding) complete = false;
            }
            if (total == 0) {
                throw new ValidationException("Enter how many units arrived for at least one product.");
            }
            dao.setStatus(c, id, complete ? "RECEIVED" : "PARTIALLY_RECEIVED");
            return new int[]{total, complete ? 1 : 0};
        });
        audit.log(u.getId(), units[1] == 1 ? "PO_RECEIVED" : "PO_PARTIALLY_RECEIVED", "PURCHASE_ORDER", id,
                units[0] + " units", ip);
        return units[0];
    }

    // ------------------------------------------------------------------ helpers

    static int parseReceiveQty(String raw, int outstanding) {
        if (raw == null || raw.isBlank()) return 0;
        int q;
        try {
            q = Integer.parseInt(raw.strip());
        } catch (NumberFormatException e) {
            throw new ValidationException("Received quantities must be whole numbers.");
        }
        if (q < 0) throw new ValidationException("Received quantities can't be negative.");
        if (q > outstanding) {
            throw new ValidationException("You can't receive more than is outstanding (" + outstanding + ") on a line.");
        }
        return q;
    }

    static BigDecimal money(String raw) {
        try {
            BigDecimal v = new BigDecimal(raw == null ? "" : raw.strip().replace("$", "").replace(",", ""));
            if (v.signum() < 0 || v.scale() > 2 || v.compareTo(new BigDecimal("1000000")) >= 0) throw new NumberFormatException();
            return v.setScale(2);
        } catch (NumberFormatException e) {
            throw new ValidationException("Enter a valid unit cost, e.g. 18.50.");
        }
    }

    private long activeSupplier(String raw) {
        long id = parseLong(raw, "Choose a supplier.");
        Supplier s = suppliers.findById(id).orElseThrow(() -> new ValidationException("Choose a supplier."));
        if (!s.isActive()) throw new ValidationException("That supplier is inactive.");
        return id;
    }

    private static LocalDate date(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return LocalDate.parse(raw.strip());
        } catch (DateTimeParseException e) {
            throw new ValidationException("Enter the expected date as YYYY-MM-DD.");
        }
    }

    private static String notes(String raw) {
        String n = Validator.trimToNull(raw);
        if (n != null && n.length() > 255) throw new ValidationException("Notes must be at most 255 characters.");
        return n;
    }

    private static long parseLong(String raw, String message) {
        try {
            return Long.parseLong(raw == null ? "" : raw.strip());
        } catch (NumberFormatException e) {
            throw new ValidationException(message);
        }
    }

    private static void requireDraft(PurchaseOrder po) {
        if (!po.isDraft()) throw new ValidationException("Lines can only be changed while the order is a draft.");
    }

    private static void requireAdmin(SessionUser u) {
        if (u == null || !u.isAdmin()) throw new ForbiddenException("Administrator role required");
    }
}
