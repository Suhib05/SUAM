package com.suam.service;

import com.suam.config.Tx;
import com.suam.dao.AuditLogDao;
import com.suam.dao.CategoryDao;
import com.suam.dao.InventoryDao;
import com.suam.dao.ProductDao;
import com.suam.dto.MovementRow;
import com.suam.dto.PageResult;
import com.suam.dto.ProductFilter;
import com.suam.dto.ProductForm;
import com.suam.dto.SessionUser;
import com.suam.exception.ForbiddenException;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.model.Category;
import com.suam.model.Product;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Product and category rules (FR-008 – FR-013). Every write checks the caller's role here,
 * in addition to the route rules in AuthenticationFilter.
 */
public class ProductService {

    static final Pattern SKU = Pattern.compile("^[A-Z0-9][A-Z0-9-]{1,39}$");
    static final BigDecimal MAX_PRICE = new BigDecimal("9999999999.99");
    static final int MAX_STOCK = 1_000_000;

    private final ProductDao products;
    private final CategoryDao categories;
    private final InventoryDao inventory;
    private final AuditLogDao audit;
    private final ZoneId zone;

    public ProductService(ProductDao products, CategoryDao categories, InventoryDao inventory,
                          AuditLogDao audit, ZoneId zone) {
        this.products = products;
        this.categories = categories;
        this.inventory = inventory;
        this.audit = audit;
        this.zone = zone;
    }

    // ------------------------------------------------------------------ reads

    public PageResult<Product> search(ProductFilter f) {
        long total = products.count(f);
        int pages = (int) Math.max(1, (total + ProductFilter.PAGE_SIZE - 1) / ProductFilter.PAGE_SIZE);
        if (f.getPage() > pages) {
            f.setPage(pages);
        }
        return new PageResult<>(products.search(f, ProductFilter.PAGE_SIZE), total, f.getPage(), ProductFilter.PAGE_SIZE);
    }

    /** Active products for pickers (adjust stock, purchase-order lines, checkout). */
    public List<Product> options() {
        return products.search(ProductFilter.from(null, null, "all", "name", "1"), 1000);
    }

    /** Exact (case-insensitive) SKU match — what a barcode scanner types. */
    public java.util.Optional<Product> findBySku(String sku) {
        if (sku == null || sku.isBlank() || sku.length() > 40) return java.util.Optional.empty();
        return products.findBySku(sku.strip());
    }

    /** Checkout search: matching active products (or a starter grid when the box is empty). */
    public List<Product> quickFind(String q) {
        String term = q == null || q.isBlank() ? null : q.strip();
        return products.search(ProductFilter.from(term, null, "all", "name", "1"), 12)
                .stream().filter(Product::isActive).toList();
    }

    public Map<String, Long> statusCounts() {
        return products.statusCounts();
    }

    public Product get(long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("Product " + id));
    }

    public List<MovementRow> history(long productId) {
        return products.recentMovements(productId, zone, 15);
    }

    public long[] salesLast30Days(long productId) {
        return products.unitsSoldLast30Days(productId);
    }

    public List<Category> allCategories() {
        return categories.findAll();
    }

    public List<Category> activeCategories() {
        return categories.findActive();
    }

    // ------------------------------------------------------------------ product writes

    public long create(SessionUser user, ProductForm form, String ip) {
        requireAdmin(user);
        Product p = validate(form, true, null);
        long id = Tx.run(c -> {
            try {
                long newId = products.insert(c, p);
                if (p.getStockQuantity() > 0) {
                    inventory.insertMovement(c, newId, "STOCK_IN", p.getStockQuantity(), 0,
                            "OPENING", null, user.getId(), "Opening stock");
                }
                return newId;
            } catch (SQLException e) {
                throw translateUnique(e);
            }
        });
        audit.log(user.getId(), "PRODUCT_CREATED", "PRODUCT", id, p.getSku() + " · " + p.getName(), ip);
        return id;
    }

    public void update(SessionUser user, long id, ProductForm form, String ip) {
        requireAdmin(user);
        Product existing = get(id);
        Product p = validate(form, false, id);
        p.setId(id);
        Tx.run(c -> {
            try {
                products.update(c, p);
                return null;
            } catch (SQLException e) {
                throw translateUnique(e);
            }
        });
        audit.log(user.getId(), "PRODUCT_UPDATED", "PRODUCT", id, describeChanges(existing, p), ip);
    }

    public void setActive(SessionUser user, long id, boolean active, String ip) {
        requireAdmin(user);
        Product p = get(id);
        if (active && !categories.findById(p.getCategoryId()).map(Category::isActive).orElse(false)) {
            throw new ValidationException("Reactivate the category “" + p.getCategoryName() + "” first.");
        }
        if (products.setActive(id, active)) {
            audit.log(user.getId(), active ? "PRODUCT_REACTIVATED" : "PRODUCT_DEACTIVATED", "PRODUCT", id, p.getSku(), ip);
        }
    }

    // ------------------------------------------------------------------ category writes

    public long createCategory(SessionUser user, String rawName, String rawDescription, String ip) {
        requireAdmin(user);
        String name = categoryName(rawName);
        String description = categoryDescription(rawDescription);
        if (categories.nameExists(name, null)) {
            throw ValidationException.field("name", "A category with this name already exists.");
        }
        long id = categories.insert(name, description);
        audit.log(user.getId(), "CATEGORY_CREATED", "CATEGORY", id, name, ip);
        return id;
    }

    public void updateCategory(SessionUser user, long id, String rawName, String rawDescription, String ip) {
        requireAdmin(user);
        categories.findById(id).orElseThrow(() -> new NotFoundException("Category " + id));
        String name = categoryName(rawName);
        String description = categoryDescription(rawDescription);
        if (categories.nameExists(name, id)) {
            throw ValidationException.field("name", "A category with this name already exists.");
        }
        categories.update(id, name, description);
        audit.log(user.getId(), "CATEGORY_UPDATED", "CATEGORY", id, name, ip);
    }

    public void setCategoryActive(SessionUser user, long id, boolean active, String ip) {
        requireAdmin(user);
        Category cat = categories.findById(id).orElseThrow(() -> new NotFoundException("Category " + id));
        if (!active && cat.getProductCount() > 0) {
            throw new ValidationException("“" + cat.getName() + "” still has " + cat.getProductCount()
                    + " active product" + (cat.getProductCount() == 1 ? "" : "s")
                    + ". Move or deactivate them first.");
        }
        if (categories.setActive(id, active)) {
            audit.log(user.getId(), active ? "CATEGORY_REACTIVATED" : "CATEGORY_DEACTIVATED", "CATEGORY", id, cat.getName(), ip);
        }
    }

    // ------------------------------------------------------------------ validation

    /** Parses and validates a product form. Collects every problem so the form shows them all at once. */
    Product validate(ProductForm f, boolean creating, Long existingId) {
        Map<String, String> errors = new LinkedHashMap<>();
        Product p = new Product();

        String sku = f.getSku().strip().toUpperCase();
        if (sku.isEmpty()) errors.put("sku", "SKU is required.");
        else if (!SKU.matcher(sku).matches())
            errors.put("sku", "Use 2–40 letters, numbers or dashes (e.g. HOD-006).");
        p.setSku(sku);

        String name = f.getName().strip();
        if (name.isEmpty()) errors.put("name", "Name is required.");
        else if (name.length() > 150) errors.put("name", "Name must be at most 150 characters.");
        p.setName(name);

        p.setDescription(optionalText(f.getDescription(), "description", 1000, errors));

        Long categoryId = parseLong(f.getCategoryId());
        if (categoryId == null) {
            errors.put("categoryId", "Choose a category.");
        } else {
            p.setCategoryId(categoryId);
        }

        BigDecimal price = parseMoney(f.getPrice());
        if (price == null) errors.put("price", "Enter a price like 49.99.");
        else if (price.signum() < 0) errors.put("price", "Price can’t be negative.");
        else if (price.compareTo(MAX_PRICE) > 0) errors.put("price", "Price is too large.");
        p.setPrice(price);

        if (creating) {
            Integer stock = parseInt(f.getInitialStock());
            if (stock == null) errors.put("initialStock", "Enter a whole number.");
            else if (stock < 0) errors.put("initialStock", "Stock can’t be negative.");
            else if (stock > MAX_STOCK) errors.put("initialStock", "That’s more than " + MAX_STOCK + ".");
            else p.setStockQuantity(stock);
        }

        Integer reorder = parseInt(f.getReorderLevel());
        if (reorder == null) errors.put("reorderLevel", "Enter a whole number.");
        else if (reorder < 0) errors.put("reorderLevel", "Reorder level can’t be negative.");
        else if (reorder > MAX_STOCK) errors.put("reorderLevel", "That’s too large.");
        else p.setReorderLevel(reorder);

        // Checks that need the database run only once the basic shape is valid.
        if (!errors.containsKey("categoryId") && categoryId != null) {
            boolean ok = categories.findById(categoryId).map(Category::isActive).orElse(false);
            if (!ok) errors.put("categoryId", "Choose an active category.");
        }
        if (!errors.containsKey("sku") && products.skuExists(sku, existingId)) {
            errors.put("sku", "Another product already uses this SKU.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return p;
    }

    private static String categoryName(String raw) {
        String name = raw == null ? "" : raw.strip();
        if (name.isEmpty()) throw ValidationException.field("name", "Category name is required.");
        if (name.length() > 80) throw ValidationException.field("name", "Name must be at most 80 characters.");
        return name;
    }

    private static String optionalText(String raw, String field, int max, Map<String, String> errors) {
        if (raw == null || raw.isBlank()) return null;
        String t = raw.strip();
        if (t.length() > max) {
            errors.put(field, "Must be at most " + max + " characters.");
        }
        return t;
    }

    private static String categoryDescription(String raw) {
        Map<String, String> errors = new LinkedHashMap<>();
        String d = optionalText(raw, "description", 255, errors);
        if (!errors.isEmpty()) throw new ValidationException(errors);
        return d;
    }

    static BigDecimal parseMoney(String raw) {
        if (raw == null) return null;
        String t = raw.strip().replace("$", "").replace(",", "");
        if (!t.matches("-?\\d{1,10}(\\.\\d{1,2})?")) return null;
        return new BigDecimal(t).setScale(2);
    }

    static Integer parseInt(String raw) {
        if (raw == null) return null;
        String t = raw.strip().replace(",", "");
        if (!t.matches("-?\\d{1,9}")) return null;
        return Integer.parseInt(t);
    }

    static Long parseLong(String raw) {
        try {
            long v = Long.parseLong(raw == null ? "" : raw.strip());
            return v > 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static void requireAdmin(SessionUser user) {
        if (user == null || !user.isAdmin()) {
            throw new ForbiddenException("Administrator role required");
        }
    }

    /** Race-safe fallback: if two admins save the same SKU at once, the unique index decides. */
    private static RuntimeException translateUnique(SQLException e) {
        if ("23505".equals(e.getSQLState())) {
            return ValidationException.field("sku", "Another product already uses this SKU.");
        }
        return new com.suam.exception.DataAccessException("product write failed", e);
    }

    private static String describeChanges(Product before, Product after) {
        StringBuilder sb = new StringBuilder();
        if (!before.getSku().equals(after.getSku())) sb.append("sku ").append(before.getSku()).append("→").append(after.getSku()).append("; ");
        if (!before.getName().equals(after.getName())) sb.append("name changed; ");
        if (before.getPrice().compareTo(after.getPrice()) != 0) sb.append("price ").append(before.getPrice()).append("→").append(after.getPrice()).append("; ");
        if (before.getReorderLevel() != after.getReorderLevel()) sb.append("reorder ").append(before.getReorderLevel()).append("→").append(after.getReorderLevel()).append("; ");
        if (before.getCategoryId() != after.getCategoryId()) sb.append("category changed; ");
        return sb.isEmpty() ? "no field changes" : sb.toString().trim();
    }
}
