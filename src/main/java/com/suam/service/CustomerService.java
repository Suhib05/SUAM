package com.suam.service;

import com.suam.dao.AuditLogDao;
import com.suam.dao.CustomerDao;
import com.suam.dao.SaleDao;
import com.suam.dto.ListQuery;
import com.suam.dto.PageResult;
import com.suam.dto.SaleRow;
import com.suam.dto.SessionUser;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.model.Customer;
import com.suam.util.Validator;

import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Customers (FR-008): Admin and Staff can register and update; nobody deletes (history stays). */
public class CustomerService {

    public static final int PAGE_SIZE = 15;
    public static final Set<String> SORTS = Set.of("name", "spent", "recent", "newest");
    private static final Pattern PHONE = Pattern.compile("^[0-9 +().-]{7,30}$");

    private final CustomerDao dao;
    private final SaleDao sales;
    private final AuditLogDao audit;
    private final ZoneId zone;

    public CustomerService(CustomerDao dao, SaleDao sales, AuditLogDao audit, ZoneId zone) {
        this.dao = dao;
        this.sales = sales;
        this.audit = audit;
        this.zone = zone;
    }

    public PageResult<Customer> search(ListQuery q) {
        String sort = SORTS.contains(q.getStatus()) ? q.getStatus() : "name";
        long total = dao.count(q.getQ());
        return new PageResult<>(dao.search(q.getQ(), sort, zone, q.getPageSize(), q.getOffset()), total, q.getPage(), q.getPageSize());
    }

    public List<Customer> quickSearch(String q) {
        return dao.quickSearch(q == null || q.isBlank() ? null : q.strip(), zone, 8);
    }

    public Customer get(long id) {
        return dao.findById(id, zone).orElseThrow(() -> new NotFoundException("Customer " + id));
    }

    public List<SaleRow> purchases(long customerId) {
        return sales.forCustomer(customerId, zone, 50);
    }

    public long create(SessionUser user, String name, String email, String phone, String ip) {
        Clean c = clean(name, email, phone, null);
        long id = dao.insert(c.name, c.email, c.phone);
        audit.log(user.getId(), "CUSTOMER_CREATED", "CUSTOMER", id, c.name, ip);
        return id;
    }

    public void update(SessionUser user, long id, String name, String email, String phone, String ip) {
        get(id);
        Clean c = clean(name, email, phone, id);
        dao.update(id, c.name, c.email, c.phone);
        audit.log(user.getId(), "CUSTOMER_UPDATED", "CUSTOMER", id, c.name, ip);
    }

    private record Clean(String name, String email, String phone) {
    }

    private Clean clean(String name, String email, String phone, Long id) {
        String n = Validator.requireText(name, "Full name", 120);
        String e = Validator.trimToNull(email);
        if (e != null) {
            e = Validator.requireEmail(e);
            if (dao.emailTaken(e, id)) {
                throw new ValidationException("Another customer already uses this email.");
            }
        }
        String p = Validator.trimToNull(phone);
        if (p != null && !PHONE.matcher(p).matches()) {
            throw new ValidationException("Enter a valid phone number (digits, spaces, + - ( ) only).");
        }
        return new Clean(n, e, p);
    }
}
