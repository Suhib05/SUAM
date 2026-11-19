package com.suam.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One bar of the "Sales This Week" chart. */
public class DayBar {

    private final LocalDate date;
    private final String label;
    private final BigDecimal total;
    private final double heightPct;
    private final boolean future;
    private final boolean selected;

    public DayBar(LocalDate date, String label, BigDecimal total, double heightPct, boolean future, boolean selected) {
        this.date = date;
        this.label = label;
        this.total = total;
        this.heightPct = heightPct;
        this.future = future;
        this.selected = selected;
    }

    public LocalDate getDate() { return date; }
    public String getLabel() { return label; }
    public BigDecimal getTotal() { return total; }
    public double getHeightPct() { return heightPct; }
    public boolean isFuture() { return future; }
    public boolean isSelected() { return selected; }
}
