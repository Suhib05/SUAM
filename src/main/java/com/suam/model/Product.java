package com.suam.model;

import com.suam.util.GarmentColours;

import java.math.BigDecimal;

/** A row of the products table, joined with its category name for display. */
public class Product {

    private long id;
    private String sku;
    private String name;
    private String description;
    private long categoryId;
    private String categoryName;
    private BigDecimal price;
    private int stockQuantity;
    private int reorderLevel;
    private boolean active;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public int getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }
    public int getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(int reorderLevel) { this.reorderLevel = reorderLevel; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    /** IN, LOW or OUT — same definitions as the dashboard (docs/METRICS.md). */
    public String getStockStatus() {
        if (stockQuantity == 0) return "OUT";
        if (stockQuantity <= reorderLevel) return "LOW";
        return "IN";
    }

    public String getStockLabel() {
        return switch (getStockStatus()) {
            case "OUT" -> "Out of stock";
            case "LOW" -> "Low stock";
            default -> "In stock";
        };
    }

    public String getColour() {
        return GarmentColours.of(name);
    }
}
