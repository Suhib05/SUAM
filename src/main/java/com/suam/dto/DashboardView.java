package com.suam.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Everything the dashboard page renders. Built by DashboardService from live data;
 * the JSP only formats it.
 */
public class DashboardView {

    // --- context
    private String version;
    private LocalDate date;
    private boolean today;
    private LocalDate maxDate;
    private String greeting;

    // --- KPI row
    private BigDecimal salesTotal;
    private Double salesChangePct;
    private String salesSparkline;
    private long itemsSold;
    private Double itemsChangePct;
    private String itemsSparkline;
    private long totalProducts;
    private long lowStockCount;
    private long outOfStockCount;
    private long inStockCount;

    // --- tables
    private List<RecentSale> recentSales;
    private List<LowStockItem> lowStockAlerts;

    // --- weekly chart
    private List<DayBar> week;
    private List<Integer> axisTicks;
    private BigDecimal weekTotal;
    private Double weekChangePct;

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public boolean isToday() { return today; }
    public void setToday(boolean today) { this.today = today; }
    public LocalDate getMaxDate() { return maxDate; }
    public void setMaxDate(LocalDate maxDate) { this.maxDate = maxDate; }
    public String getGreeting() { return greeting; }
    public void setGreeting(String greeting) { this.greeting = greeting; }

    public BigDecimal getSalesTotal() { return salesTotal; }
    public void setSalesTotal(BigDecimal salesTotal) { this.salesTotal = salesTotal; }
    public Double getSalesChangePct() { return salesChangePct; }
    public void setSalesChangePct(Double salesChangePct) { this.salesChangePct = salesChangePct; }
    public String getSalesSparkline() { return salesSparkline; }
    public void setSalesSparkline(String salesSparkline) { this.salesSparkline = salesSparkline; }
    public long getItemsSold() { return itemsSold; }
    public void setItemsSold(long itemsSold) { this.itemsSold = itemsSold; }
    public Double getItemsChangePct() { return itemsChangePct; }
    public void setItemsChangePct(Double itemsChangePct) { this.itemsChangePct = itemsChangePct; }
    public String getItemsSparkline() { return itemsSparkline; }
    public void setItemsSparkline(String itemsSparkline) { this.itemsSparkline = itemsSparkline; }
    public long getTotalProducts() { return totalProducts; }
    public void setTotalProducts(long totalProducts) { this.totalProducts = totalProducts; }
    public long getLowStockCount() { return lowStockCount; }
    public void setLowStockCount(long lowStockCount) { this.lowStockCount = lowStockCount; }
    public long getOutOfStockCount() { return outOfStockCount; }
    public void setOutOfStockCount(long outOfStockCount) { this.outOfStockCount = outOfStockCount; }
    public long getInStockCount() { return inStockCount; }
    public void setInStockCount(long inStockCount) { this.inStockCount = inStockCount; }

    public List<RecentSale> getRecentSales() { return recentSales; }
    public void setRecentSales(List<RecentSale> recentSales) { this.recentSales = recentSales; }
    public List<LowStockItem> getLowStockAlerts() { return lowStockAlerts; }
    public void setLowStockAlerts(List<LowStockItem> lowStockAlerts) { this.lowStockAlerts = lowStockAlerts; }

    public List<DayBar> getWeek() { return week; }
    public void setWeek(List<DayBar> week) { this.week = week; }
    public List<Integer> getAxisTicks() { return axisTicks; }
    public void setAxisTicks(List<Integer> axisTicks) { this.axisTicks = axisTicks; }
    public BigDecimal getWeekTotal() { return weekTotal; }
    public void setWeekTotal(BigDecimal weekTotal) { this.weekTotal = weekTotal; }
    public Double getWeekChangePct() { return weekChangePct; }
    public void setWeekChangePct(Double weekChangePct) { this.weekChangePct = weekChangePct; }

    // --- derived values for the view

    /** Products needing attention: low + out of stock. Drives the notification bell. */
    public long getAttentionCount() {
        return lowStockCount + outOfStockCount;
    }

    private double share(long part) {
        return totalProducts == 0 ? 0 : part * 100.0 / totalProducts;
    }

    public double getInStockPct() { return share(inStockCount); }
    public double getLowStockPct() { return share(lowStockCount); }
    public double getOutOfStockPct() { return share(outOfStockCount); }
}
