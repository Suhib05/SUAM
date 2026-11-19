package com.suam.dto;

import com.suam.model.Product;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Raw form values exactly as typed, so a form with errors can be shown again unchanged.
 * Parsing and validation happen in ProductService.
 */
public class ProductForm {

    private String sku = "";
    private String name = "";
    private String description = "";
    private String categoryId = "";
    private String price = "";
    private String initialStock = "0";
    private String reorderLevel = "5";

    public static ProductForm from(HttpServletRequest req) {
        ProductForm f = new ProductForm();
        f.sku = nz(req.getParameter("sku"));
        f.name = nz(req.getParameter("name"));
        f.description = nz(req.getParameter("description"));
        f.categoryId = nz(req.getParameter("categoryId"));
        f.price = nz(req.getParameter("price"));
        f.initialStock = nz(req.getParameter("initialStock"));
        f.reorderLevel = nz(req.getParameter("reorderLevel"));
        return f;
    }

    public static ProductForm of(Product p) {
        ProductForm f = new ProductForm();
        f.sku = p.getSku();
        f.name = p.getName();
        f.description = p.getDescription() == null ? "" : p.getDescription();
        f.categoryId = String.valueOf(p.getCategoryId());
        f.price = p.getPrice().toPlainString();
        f.initialStock = String.valueOf(p.getStockQuantity());
        f.reorderLevel = String.valueOf(p.getReorderLevel());
        return f;
    }

    /** Builder used by tests. */
    public static ProductForm of(String sku, String name, String description, String categoryId,
                                 String price, String initialStock, String reorderLevel) {
        ProductForm f = new ProductForm();
        f.sku = sku; f.name = name; f.description = description; f.categoryId = categoryId;
        f.price = price; f.initialStock = initialStock; f.reorderLevel = reorderLevel;
        return f;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCategoryId() { return categoryId; }
    public String getPrice() { return price; }
    public String getInitialStock() { return initialStock; }
    public String getReorderLevel() { return reorderLevel; }
}
