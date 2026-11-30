package com.suam.model;

import java.math.BigDecimal;

public class Supplier {
    private long id;
    private String companyName;
    private String contactName;
    private String email;
    private String phone;
    private String address;
    private boolean active;
    private long orders;
    private long openOrders;
    private BigDecimal totalOrdered = BigDecimal.ZERO;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String v) { this.companyName = v; }
    public String getContactName() { return contactName; }
    public void setContactName(String v) { this.contactName = v; }
    public String getEmail() { return email; }
    public void setEmail(String v) { this.email = v; }
    public String getPhone() { return phone; }
    public void setPhone(String v) { this.phone = v; }
    public String getAddress() { return address; }
    public void setAddress(String v) { this.address = v; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { this.active = v; }
    public long getOrders() { return orders; }
    public void setOrders(long v) { this.orders = v; }
    public long getOpenOrders() { return openOrders; }
    public void setOpenOrders(long v) { this.openOrders = v; }
    public BigDecimal getTotalOrdered() { return totalOrdered; }
    public void setTotalOrdered(BigDecimal v) { this.totalOrdered = v == null ? BigDecimal.ZERO : v; }
    public String getInitials() {
        String[] parts = companyName == null ? new String[0] : companyName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty() && Character.isLetter(p.charAt(0)) && sb.length() < 2) sb.append(Character.toUpperCase(p.charAt(0)));
        }
        return sb.toString();
    }
}
