package com.suam.service;

import com.suam.dao.AuditLogDao;
import com.suam.dao.SupplierDao;
import com.suam.dto.SessionUser;
import com.suam.exception.ForbiddenException;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.model.Supplier;
import com.suam.util.Validator;

import java.util.List;
import java.util.Set;

/** Suppliers (FR-009, Admin only). Deactivating keeps every purchase order. */
public class SupplierService {

    public static final Set<String> STATUSES = Set.of("active", "inactive", "all");

    private final SupplierDao dao;
    private final AuditLogDao audit;

    public SupplierService(SupplierDao dao, AuditLogDao audit) {
        this.dao = dao;
        this.audit = audit;
    }

    public List<Supplier> search(SessionUser u, String q, String status) {
        requireAdmin(u);
        return dao.search(q, STATUSES.contains(status) ? status : "active");
    }

    public List<Supplier> active() {
        return dao.search(null, "active");
    }

    public long[] counts() {
        return dao.statusCounts();
    }

    public Supplier get(SessionUser u, long id) {
        requireAdmin(u);
        return dao.findById(id).orElseThrow(() -> new NotFoundException("Supplier " + id));
    }

    public long create(SessionUser u, Supplier form, String ip) {
        requireAdmin(u);
        Supplier s = clean(form);
        long id = dao.insert(s);
        audit.log(u.getId(), "SUPPLIER_CREATED", "SUPPLIER", id, s.getCompanyName(), ip);
        return id;
    }

    public void update(SessionUser u, long id, Supplier form, String ip) {
        requireAdmin(u);
        get(u, id);
        Supplier s = clean(form);
        s.setId(id);
        dao.update(s);
        audit.log(u.getId(), "SUPPLIER_UPDATED", "SUPPLIER", id, s.getCompanyName(), ip);
    }

    public void setActive(SessionUser u, long id, boolean active, String ip) {
        requireAdmin(u);
        Supplier s = get(u, id);
        if (!active && s.getOpenOrders() > 0) {
            throw new ValidationException("This supplier has " + s.getOpenOrders()
                    + " open purchase order(s). Receive or cancel them first.");
        }
        if (dao.setActive(id, active)) {
            audit.log(u.getId(), active ? "SUPPLIER_REACTIVATED" : "SUPPLIER_DEACTIVATED", "SUPPLIER", id, s.getCompanyName(), ip);
        }
    }

    static Supplier clean(Supplier f) {
        Supplier s = new Supplier();
        s.setCompanyName(Validator.requireText(f.getCompanyName(), "Company name", 150));
        s.setContactName(optional(f.getContactName(), "Contact name", 120));
        String email = Validator.trimToNull(f.getEmail());
        s.setEmail(email == null ? null : Validator.requireEmail(email));
        String phone = Validator.trimToNull(f.getPhone());
        if (phone != null && !phone.matches("^[0-9 +().-]{7,30}$")) {
            throw new ValidationException("Enter a valid phone number.");
        }
        s.setPhone(phone);
        s.setAddress(optional(f.getAddress(), "Address", 255));
        return s;
    }

    private static String optional(String v, String field, int max) {
        String t = Validator.trimToNull(v);
        if (t != null && t.length() > max) throw new ValidationException(field + " must be at most " + max + " characters.");
        return t;
    }

    private static void requireAdmin(SessionUser u) {
        if (u == null || !u.isAdmin()) throw new ForbiddenException("Administrator role required");
    }
}
