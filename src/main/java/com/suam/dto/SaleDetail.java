package com.suam.dto;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Everything on the sale page and the printed receipt. */
public class SaleDetail extends SaleRow {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.US);

    private String customerEmail;
    private String customerPhone;
    private String currency;
    private String notes;
    private LocalDateTime cancelledAt;
    private String cancelledBy;
    private List<SaleLine> lines;

    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
    public String getCancelledWhen() { return cancelledAt == null ? "" : cancelledAt.format(WHEN); }
    public String getCancelledBy() { return cancelledBy; }
    public void setCancelledBy(String cancelledBy) { this.cancelledBy = cancelledBy; }
    public List<SaleLine> getLines() { return lines; }
    public void setLines(List<SaleLine> lines) { this.lines = lines; }
}
