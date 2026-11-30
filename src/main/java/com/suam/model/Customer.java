package com.suam.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** A customer plus the purchase stats shown in lists. */
public class Customer {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);

    private long id;
    private String fullName;
    private String email;
    private String phone;
    private LocalDateTime createdAt;
    private long orders;
    private BigDecimal totalSpent = BigDecimal.ZERO;
    private LocalDateTime lastPurchase;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public long getOrders() { return orders; }
    public void setOrders(long orders) { this.orders = orders; }
    public BigDecimal getTotalSpent() { return totalSpent; }
    public void setTotalSpent(BigDecimal totalSpent) { this.totalSpent = totalSpent == null ? BigDecimal.ZERO : totalSpent; }
    public LocalDateTime getLastPurchase() { return lastPurchase; }
    public void setLastPurchase(LocalDateTime lastPurchase) { this.lastPurchase = lastPurchase; }

    public String getSince() { return createdAt == null ? "" : createdAt.format(DAY); }
    public String getLastPurchaseLabel() { return lastPurchase == null ? "Never" : lastPurchase.format(DAY); }

    public String getInitials() {
        String[] parts = fullName == null ? new String[0] : fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty() && sb.length() < 2) sb.append(Character.toUpperCase(p.charAt(0)));
        }
        return sb.toString();
    }

    public BigDecimal getAverageOrder() {
        return orders == 0 ? BigDecimal.ZERO
                : totalSpent.divide(BigDecimal.valueOf(orders), 2, java.math.RoundingMode.HALF_UP);
    }
}
