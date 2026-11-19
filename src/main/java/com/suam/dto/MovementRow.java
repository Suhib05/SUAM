package com.suam.dto;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** One inventory_transactions row for a product's stock history. */
public class MovementRow {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.US);

    private final LocalDateTime createdAt;
    private final String type;
    private final int change;
    private final int previousQuantity;
    private final int newQuantity;
    private final String referenceType;
    private final Long referenceId;
    private final String userName;
    private final String notes;

    public MovementRow(LocalDateTime createdAt, String type, int change, int previousQuantity, int newQuantity,
                       String referenceType, Long referenceId, String userName, String notes) {
        this.createdAt = createdAt;
        this.type = type;
        this.change = change;
        this.previousQuantity = previousQuantity;
        this.newQuantity = newQuantity;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.userName = userName;
        this.notes = notes;
    }

    public String getWhen() { return createdAt.format(WHEN); }
    public String getType() { return type; }
    public int getChange() { return change; }
    public boolean isIncrease() { return change > 0; }
    public int getPreviousQuantity() { return previousQuantity; }
    public int getNewQuantity() { return newQuantity; }
    public String getUserName() { return userName; }
    public String getNotes() { return notes; }

    public String getTypeLabel() {
        return switch (type) {
            case "STOCK_IN" -> "OPENING".equals(referenceType) ? "Opening stock" : "Stock in";
            case "SALE" -> "Sale";
            case "SALE_REVERSAL" -> "Sale reversal";
            case "ADJUSTMENT" -> "Adjustment";
            default -> type;
        };
    }

    /** "S-10042", "Receipt #7" or empty. */
    public String getReference() {
        if (referenceId == null || referenceType == null) return "";
        return switch (referenceType) {
            case "SALE" -> "S-" + referenceId;
            case "PO_RECEIPT" -> "Receipt #" + referenceId;
            default -> "";
        };
    }

    public Long getSaleId() {
        return "SALE".equals(referenceType) ? referenceId : null;
    }
}
