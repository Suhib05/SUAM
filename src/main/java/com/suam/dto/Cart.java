package com.suam.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The checkout cart, kept in the HTTP session. It stores only product ids and quantities —
 * names, prices and stock are always re-read from the database, so a stale or tampered
 * session can never change what a customer pays.
 */
public class Cart implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String SESSION_KEY = "suam.cart";
    public static final int MAX_LINES = 50;
    public static final int MAX_QTY = 999;

    private final LinkedHashMap<Long, Integer> lines = new LinkedHashMap<>();
    private Long customerId;
    private String paymentMethod = "CARD";
    private String notes;

    /** Adds qty (clamped to 1..MAX_QTY per line). @return false if the cart is full */
    public synchronized boolean add(long productId, int qty) {
        if (!lines.containsKey(productId) && lines.size() >= MAX_LINES) {
            return false;
        }
        int next = lines.getOrDefault(productId, 0) + Math.max(1, qty);
        lines.put(productId, Math.min(MAX_QTY, next));
        return true;
    }

    /** Sets a quantity; 0 or less removes the line. */
    public synchronized void set(long productId, int qty) {
        if (!lines.containsKey(productId)) return;
        if (qty <= 0) lines.remove(productId);
        else lines.put(productId, Math.min(MAX_QTY, qty));
    }

    public synchronized void remove(long productId) {
        lines.remove(productId);
    }

    public synchronized void clear() {
        lines.clear();
        customerId = null;
        paymentMethod = "CARD";
        notes = null;
    }

    public synchronized Map<Long, Integer> getLines() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(lines));
    }

    public synchronized boolean isEmpty() { return lines.isEmpty(); }

    public synchronized int getUnits() {
        return lines.values().stream().mapToInt(Integer::intValue).sum();
    }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String m) {
        this.paymentMethod = "CASH".equals(m) || "CARD".equals(m) || "OTHER".equals(m) ? m : "CARD";
    }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
