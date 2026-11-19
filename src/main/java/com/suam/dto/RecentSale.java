package com.suam.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class RecentSale {

    private final long id;
    private final String customerName;
    private final long itemCount;
    private final BigDecimal total;
    private final LocalDateTime createdAt;   // already in the business time zone
    private final String status;

    public RecentSale(long id, String customerName, long itemCount, BigDecimal total,
                      LocalDateTime createdAt, String status) {
        this.id = id;
        this.customerName = customerName;
        this.itemCount = itemCount;
        this.total = total;
        this.createdAt = createdAt;
        this.status = status;
    }

    public long getId() { return id; }
    public String getSaleNumber() { return "S-" + id; }
    public String getCustomerName() { return customerName; }
    public boolean isWalkIn() { return customerName == null; }
    public long getItemCount() { return itemCount; }
    public BigDecimal getTotal() { return total; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getStatus() { return status; }
    public boolean isCancelled() { return "CANCELLED".equals(status); }

    private static final java.time.format.DateTimeFormatter TIME =
            java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.US);
    private static final java.time.format.DateTimeFormatter DAY_TIME =
            java.time.format.DateTimeFormatter.ofPattern("MMM d, h:mm a", java.util.Locale.US);

    /** "4:52 PM" */
    public String getTimeLabel() {
        return createdAt.format(TIME);
    }

    /** "Nov 16, 4:52 PM" */
    public String getDayTimeLabel() {
        return createdAt.format(DAY_TIME);
    }
}
