package com.suam.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** A sale as listed in history tables (time already in the business time zone). */
public class SaleRow {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.US);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US);

    private long id;
    private LocalDateTime createdAt;
    private Long customerId;
    private String customerName;
    private long itemCount;
    private BigDecimal total;
    private String paymentMethod;
    private String status;
    private String processedBy;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNumber() { return "S-" + id; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getWhen() { return createdAt.format(WHEN); }
    public String getDay() { return createdAt.format(DAY); }
    public String getTime() { return createdAt.format(TIME); }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public boolean isWalkIn() { return customerId == null; }
    public long getItemCount() { return itemCount; }
    public void setItemCount(long itemCount) { this.itemCount = itemCount; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getPaymentLabel() {
        return switch (paymentMethod == null ? "" : paymentMethod) {
            case "CASH" -> "Cash";
            case "CARD" -> "Card";
            default -> "Other";
        };
    }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isCancelled() { return "CANCELLED".equals(status); }
    public String getProcessedBy() { return processedBy; }
    public void setProcessedBy(String processedBy) { this.processedBy = processedBy; }
}
