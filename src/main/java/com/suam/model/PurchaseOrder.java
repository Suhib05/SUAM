package com.suam.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** A purchase order with its lines and deliveries (FR-010). */
public class PurchaseOrder {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.US);

    private long id;
    private long supplierId;
    private String supplierName;
    private String status;
    private LocalDate orderDate;
    private LocalDate expectedDate;
    private BigDecimal total = BigDecimal.ZERO;
    private String notes;
    private String createdBy;
    private LocalDateTime createdAt;
    private long unitsOrdered;
    private long unitsReceived;
    private List<Line> lines = List.of();
    private List<Receipt> receipts = List.of();

    public static class Line {
        private final long id;
        private final long productId;
        private final String sku;
        private final String name;
        private final int ordered;
        private final int received;
        private final BigDecimal unitCost;
        private final int stock;

        public Line(long id, long productId, String sku, String name, int ordered, int received, BigDecimal unitCost, int stock) {
            this.id = id;
            this.productId = productId;
            this.sku = sku;
            this.name = name;
            this.ordered = ordered;
            this.received = received;
            this.unitCost = unitCost;
            this.stock = stock;
        }

        public long getId() { return id; }
        public long getProductId() { return productId; }
        public String getSku() { return sku; }
        public String getName() { return name; }
        public int getOrdered() { return ordered; }
        public int getReceived() { return received; }
        public int getOutstanding() { return ordered - received; }
        public BigDecimal getUnitCost() { return unitCost; }
        public BigDecimal getLineTotal() { return unitCost.multiply(BigDecimal.valueOf(ordered)); }
        public int getStock() { return stock; }
        public int getProgressPct() { return ordered == 0 ? 0 : received * 100 / ordered; }
        public String getColour() { return com.suam.util.GarmentColours.of(name); }
    }

    public static class Receipt {
        private final long id;
        private final LocalDateTime at;
        private final String receivedBy;
        private final String notes;
        private final String summary;
        private final long units;

        public Receipt(long id, LocalDateTime at, String receivedBy, String notes, String summary, long units) {
            this.id = id;
            this.at = at;
            this.receivedBy = receivedBy;
            this.notes = notes;
            this.summary = summary;
            this.units = units;
        }

        public long getId() { return id; }
        public String getWhen() { return at.format(WHEN); }
        public String getReceivedBy() { return receivedBy; }
        public String getNotes() { return notes; }
        public String getSummary() { return summary; }
        public long getUnits() { return units; }
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNumber() { return "PO-" + id; }
    public long getSupplierId() { return supplierId; }
    public void setSupplierId(long v) { this.supplierId = v; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String v) { this.supplierName = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public String getStatusLabel() {
        return switch (status) {
            case "DRAFT" -> "Draft";
            case "ORDERED" -> "Ordered";
            case "PARTIALLY_RECEIVED" -> "Partially received";
            case "RECEIVED" -> "Received";
            case "CANCELLED" -> "Cancelled";
            default -> status;
        };
    }
    public boolean isDraft() { return "DRAFT".equals(status); }
    public boolean isReceivable() { return "ORDERED".equals(status) || "PARTIALLY_RECEIVED".equals(status); }
    public boolean isCancellable() { return "DRAFT".equals(status) || "ORDERED".equals(status); }
    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate v) { this.orderDate = v; }
    public String getOrderDateLabel() { return orderDate == null ? "—" : orderDate.format(DAY); }
    public LocalDate getExpectedDate() { return expectedDate; }
    public void setExpectedDate(LocalDate v) { this.expectedDate = v; }
    public String getExpectedDateLabel() { return expectedDate == null ? "—" : expectedDate.format(DAY); }
    public boolean isOverdue() {
        return isReceivable() && expectedDate != null && expectedDate.isBefore(LocalDate.now());
    }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal v) { this.total = v == null ? BigDecimal.ZERO : v; }
    public String getNotes() { return notes; }
    public void setNotes(String v) { this.notes = v; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String v) { this.createdBy = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt = v; }
    public String getCreatedLabel() { return createdAt == null ? "" : createdAt.format(DAY); }
    public long getUnitsOrdered() { return unitsOrdered; }
    public void setUnitsOrdered(long v) { this.unitsOrdered = v; }
    public long getUnitsReceived() { return unitsReceived; }
    public void setUnitsReceived(long v) { this.unitsReceived = v; }
    public int getProgressPct() { return unitsOrdered == 0 ? 0 : (int) (unitsReceived * 100 / unitsOrdered); }
    public List<Line> getLines() { return lines; }
    public void setLines(List<Line> v) { this.lines = v; }
    public List<Receipt> getReceipts() { return receipts; }
    public void setReceipts(List<Receipt> v) { this.receipts = v; }
}
