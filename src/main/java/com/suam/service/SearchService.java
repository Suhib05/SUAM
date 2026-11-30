package com.suam.service;

import com.suam.dao.CustomerDao;
import com.suam.dao.ProductDao;
import com.suam.dao.SaleDao;
import com.suam.dao.SupplierDao;
import com.suam.dto.ListQuery;
import com.suam.dto.ProductFilter;
import com.suam.dto.SaleRow;
import com.suam.dto.SessionUser;
import com.suam.model.Customer;
import com.suam.model.Product;
import com.suam.model.Supplier;

import java.time.ZoneId;
import java.util.List;
import java.util.Set;

/** The top-bar search: products, customers, sales and (for Admins) suppliers in one place. */
public class SearchService {

    public record Results(String q, List<Product> products, List<Customer> customers, List<SaleRow> sales,
                          List<Supplier> suppliers) {
        public String getQ() { return q; }
        public List<Product> getProducts() { return products; }
        public List<Customer> getCustomers() { return customers; }
        public List<SaleRow> getSales() { return sales; }
        public List<Supplier> getSuppliers() { return suppliers; }
        public int getTotal() { return products.size() + customers.size() + sales.size() + suppliers.size(); }
    }

    private final ProductDao products;
    private final CustomerDao customers;
    private final SaleDao sales;
    private final SupplierDao suppliers;
    private final ZoneId zone;

    public SearchService(ProductDao products, CustomerDao customers, SaleDao sales, SupplierDao suppliers, ZoneId zone) {
        this.products = products;
        this.customers = customers;
        this.sales = sales;
        this.suppliers = suppliers;
        this.zone = zone;
    }

    public Results search(SessionUser user, String raw) {
        String q = raw == null ? "" : raw.strip();
        if (q.length() > 100) q = q.substring(0, 100);
        if (q.isEmpty()) return new Results("", List.of(), List.of(), List.of(), List.of());
        ProductFilter pf = ProductFilter.from(q, null, "all", "name", "1");
        ListQuery sq = ListQuery.of(q, "all", Set.of("all"), "all", null, null, null, "1", 6);
        return new Results(q,
                products.search(pf, 6),
                customers.search(q, "name", zone, 6, 0),
                sales.search(sales.where(sq, zone), zone, 6, 0),
                user.isAdmin() ? suppliers.search(q, "all").stream().limit(6).toList() : List.of());
    }
}
