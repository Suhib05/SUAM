package com.suam.dto;

import com.suam.util.GarmentColours;

import java.math.BigDecimal;

/** One line of a sale, a cart, or a purchase order. */
public class SaleLine {

    private final long productId;
    private final String sku;
    private final String name;
    private final String category;
    private final int quantity;
    private final BigDecimal unitPrice;
    private final int stock;          // current stock (cart / PO screens); -1 when not relevant
    private final boolean active;

    public SaleLine(long productId, String sku, String name, String category, int quantity,
                    BigDecimal unitPrice, int stock, boolean active) {
        this.productId = productId;
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.stock = stock;
        this.active = active;
    }

    public long getProductId() { return productId; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getLineTotal() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
    public int getStock() { return stock; }
    public boolean isActive() { return active; }
    public String getColour() { return GarmentColours.of(name); }

    /** Cart warning: product no longer sellable or not enough stock. */
    public String getProblem() {
        if (stock < 0) return null;
        if (!active) return "No longer for sale";
        if (stock == 0) return "Out of stock";
        if (quantity > stock) return "Only " + stock + " in stock";
        return null;
    }
}
