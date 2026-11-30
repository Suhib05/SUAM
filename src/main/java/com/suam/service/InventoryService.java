package com.suam.service;

import com.suam.config.Tx;
import com.suam.dao.AuditLogDao;
import com.suam.dao.InventoryDao;
import com.suam.dto.ListQuery;
import com.suam.dto.PageResult;
import com.suam.dto.SessionUser;
import com.suam.exception.ForbiddenException;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.util.Validator;

import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Stock adjustments (FR-004, Admin) and the movement history. */
public class InventoryService {

    public static final int PAGE_SIZE = 20;
    public static final Set<String> TYPES = Set.of("all", "STOCK_IN", "SALE", "ADJUSTMENT", "SALE_REVERSAL");

    /** Allowed reasons — a fixed list keeps reports meaningful. */
    public static final Map<String, String> REASONS = new LinkedHashMap<>();
    static {
        REASONS.put("COUNT", "Stock count correction");
        REASONS.put("DAMAGED", "Damaged / unsellable");
        REASONS.put("LOST", "Lost or stolen");
        REASONS.put("FOUND", "Found stock");
        REASONS.put("RETURN_CUSTOMER", "Customer return (restock)");
        REASONS.put("RETURN_SUPPLIER", "Returned to supplier");
        REASONS.put("OTHER", "Other");
    }

    public enum Mode { ADD, REMOVE, SET }

    private final InventoryDao dao;
    private final AuditLogDao audit;
    private final ZoneId zone;

    public InventoryService(InventoryDao dao, AuditLogDao audit, ZoneId zone) {
        this.dao = dao;
        this.audit = audit;
        this.zone = zone;
    }

    public PageResult<InventoryDao.Movement> movements(ListQuery q) {
        InventoryDao.Where w = dao.where(q.getStatus(), q.getRefId(), q.getFrom(), q.getTo(), zone);
        long total = dao.count(w);
        return new PageResult<>(dao.search(w, zone, q.getPageSize(), q.getOffset()), total, q.getPage(), q.getPageSize());
    }

    /**
     * Applies an adjustment and returns the new stock level. Never lets stock go below zero.
     *
     * @param modeRaw ADD, REMOVE or SET (to a counted quantity)
     */
    public int adjust(SessionUser user, long productId, String modeRaw, String qtyRaw, String reasonKey,
                      String note, String ip) {
        if (user == null || !user.isAdmin()) {
            throw new ForbiddenException("Only an Admin can adjust stock");
        }
        Mode mode = parseMode(modeRaw);
        int qty = parseQty(qtyRaw, mode == Mode.SET ? 0 : 1);
        if (!REASONS.containsKey(reasonKey)) {
            throw new ValidationException("Choose a reason for the adjustment.");
        }
        String extra = Validator.trimToNull(note);
        if (extra != null && extra.length() > 200) {
            throw new ValidationException("Note must be at most 200 characters.");
        }
        if ("OTHER".equals(reasonKey) && extra == null) {
            throw new ValidationException("Describe the reason when you choose \"Other\".");
        }
        String notes = REASONS.get(reasonKey) + (extra == null ? "" : " — " + extra);

        int[] result = Tx.run(c -> {
            Object[] row = dao.lockProduct(c, productId).orElseThrow(() -> new NotFoundException("Product " + productId));
            int current = (Integer) row[1];
            int change = change(mode, current, qty);
            if (change == 0) {
                throw new ValidationException("That wouldn't change the stock (it's already " + current + ").");
            }
            if (current + change < 0) {
                throw new ValidationException("Stock can't go below zero — only " + current + " on hand.");
            }
            dao.setStock(c, productId, current + change);
            dao.insertMovement(c, productId, "ADJUSTMENT", change, current, "MANUAL", null, user.getId(), notes);
            return new int[]{current, current + change};
        });
        audit.log(user.getId(), "STOCK_ADJUSTED", "PRODUCT", productId,
                result[0] + " → " + result[1] + " (" + REASONS.get(reasonKey) + ")", ip);
        return result[1];
    }

    // ------------------------------------------------------------------ pure helpers (unit-tested)

    static int change(Mode mode, int current, int qty) {
        return switch (mode) {
            case ADD -> qty;
            case REMOVE -> -qty;
            case SET -> qty - current;
        };
    }

    static Mode parseMode(String raw) {
        try {
            return Mode.valueOf(raw == null ? "" : raw);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Choose add, remove or set.");
        }
    }

    static int parseQty(String raw, int min) {
        try {
            int q = Integer.parseInt(raw == null ? "" : raw.strip());
            if (q < min || q > 100_000) throw new NumberFormatException();
            return q;
        } catch (NumberFormatException e) {
            throw new ValidationException("Enter a whole number" + (min == 0 ? " (0 or more)." : " greater than 0."));
        }
    }
}
