package com.suam.dto;

public class LowStockItem {

    private final long productId;
    private final String sku;
    private final String name;
    private final String category;
    private final int quantity;
    private final int reorderLevel;

    public LowStockItem(long productId, String sku, String name, String category, int quantity, int reorderLevel) {
        this.productId = productId;
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.quantity = quantity;
        this.reorderLevel = reorderLevel;
    }

    public long getProductId() { return productId; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getQuantity() { return quantity; }
    public int getReorderLevel() { return reorderLevel; }
    public boolean isOutOfStock() { return quantity == 0; }

    /** Illustration colour, taken from the colour word in the product name. */
    public String getColour() {
        return com.suam.util.GarmentColours.of(name);
    }

    /** Two-letter monogram for the product tile (until product images exist). */
    public String getMonogram() {
        String c = category == null || category.isBlank() ? name : category;
        return c.substring(0, Math.min(2, c.length())).toUpperCase();
    }
}
