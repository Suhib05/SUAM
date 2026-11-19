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

    private static final String[][] COLOURS = {
            {"navy", "#2E3A5C"}, {"charcoal", "#4A4A4A"}, {"black", "#2B2B2B"}, {"white", "#F4F1EA"},
            {"cream", "#EFE6D2"}, {"natural", "#E4D6BC"}, {"sand", "#D8C3A0"}, {"camel", "#B8875A"},
            {"walnut", "#6B4A35"}, {"olive", "#6B7445"}, {"red", "#A8443A"}, {"indigo", "#34477A"},
            {"light wash", "#8FA8C8"}, {"blue", "#4E6C9A"}};

    /** Illustration colour, taken from the colour word in the product name. */
    public String getColour() {
        String n = name.toLowerCase();
        for (String[] c : COLOURS) {
            if (n.contains(c[0])) {
                return c[1];
            }
        }
        return "#9A704C";
    }

    /** Two-letter monogram for the product tile (until product images exist). */
    public String getMonogram() {
        String c = category == null || category.isBlank() ? name : category;
        return c.substring(0, Math.min(2, c.length())).toUpperCase();
    }
}
