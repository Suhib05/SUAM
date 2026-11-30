package com.suam.service;

import com.suam.dao.AuditLogDao;
import com.suam.dao.ReportDao;
import com.suam.dao.ReportDao.Row;
import com.suam.dto.ReportRange;
import com.suam.dto.SessionUser;
import com.suam.exception.ForbiddenException;
import com.suam.util.Csv;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Sales and inventory reports plus CSV exports (FR-011, Admin only). */
public class ReportService {

    private final ReportDao dao;
    private final AuditLogDao audit;
    private final ZoneId zone;

    public ReportService(ReportDao dao, AuditLogDao audit, ZoneId zone) {
        this.dao = dao;
        this.audit = audit;
        this.zone = zone;
    }

    public LocalDate today() {
        return LocalDate.now(zone);
    }

    public ReportDao.Summary summary(SessionUser u, ReportRange r) {
        requireAdmin(u);
        return dao.summary(r.getFrom(), r.getTo(), zone);
    }

    /** One bar per day (or per week when the range is longer than ~3 months). */
    public static class Bar {
        private final String label;
        private final String tip;
        private final BigDecimal amount;
        private final double heightPct;

        Bar(String label, String tip, BigDecimal amount, double heightPct) {
            this.label = label;
            this.tip = tip;
            this.amount = amount;
            this.heightPct = heightPct;
        }

        public String getLabel() { return label; }
        public String getTip() { return tip; }
        public BigDecimal getAmount() { return amount; }
        public double getHeightPct() { return heightPct; }
    }

    public List<Bar> chart(SessionUser u, ReportRange r) {
        requireAdmin(u);
        Map<LocalDate, BigDecimal> days = dao.daily(r.getFrom(), r.getTo(), zone);
        return bars(days);
    }

    static List<Bar> bars(Map<LocalDate, BigDecimal> days) {
        List<Map.Entry<LocalDate, BigDecimal>> entries = new ArrayList<>(days.entrySet());
        int bucket = entries.size() > 92 ? 7 : 1;
        List<LocalDate> starts = new ArrayList<>();
        List<BigDecimal> sums = new ArrayList<>();
        for (int i = 0; i < entries.size(); i += bucket) {
            BigDecimal s = BigDecimal.ZERO;
            for (int j = i; j < Math.min(i + bucket, entries.size()); j++) s = s.add(entries.get(j).getValue());
            starts.add(entries.get(i).getKey());
            sums.add(s);
        }
        BigDecimal max = sums.stream().reduce(BigDecimal.ZERO, BigDecimal::max);
        List<Bar> out = new ArrayList<>();
        int labelEvery = Math.max(1, (int) Math.ceil(starts.size() / 10.0));
        for (int i = 0; i < starts.size(); i++) {
            LocalDate d = starts.get(i);
            String label = i % labelEvery == 0
                    ? (starts.size() <= 7 ? d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.US)
                    : d.getMonth().getDisplayName(TextStyle.SHORT, Locale.US) + " " + d.getDayOfMonth())
                    : "";
            String tip = (bucket > 1 ? "Week of " : "") + d.getMonth().getDisplayName(TextStyle.SHORT, Locale.US) + " " + d.getDayOfMonth();
            double pct = max.signum() == 0 ? 0 : sums.get(i).doubleValue() * 100 / max.doubleValue();
            out.add(new Bar(label, tip, sums.get(i), pct));
        }
        return out;
    }

    public List<Row> bestSellers(SessionUser u, ReportRange r) {
        requireAdmin(u);
        return dao.bestSellers(r.getFrom(), r.getTo(), zone, 10);
    }

    public List<Row> byCategory(SessionUser u, ReportRange r) {
        requireAdmin(u);
        return withShares(dao.byCategory(r.getFrom(), r.getTo(), zone));
    }

    public List<Row> byPayment(SessionUser u, ReportRange r) {
        requireAdmin(u);
        return withShares(dao.byPayment(r.getFrom(), r.getTo(), zone));
    }

    public List<Row> byStaff(SessionUser u, ReportRange r) {
        requireAdmin(u);
        return withShares(dao.byStaff(r.getFrom(), r.getTo(), zone));
    }

    public List<Object[]> inventoryByCategory(SessionUser u) {
        requireAdmin(u);
        return dao.inventoryByCategory();
    }

    static List<Row> withShares(List<Row> rows) {
        BigDecimal total = rows.stream().map(Row::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        for (Row r : rows) {
            r.setSharePct(total.signum() == 0 ? 0 : r.getAmount().doubleValue() * 100 / total.doubleValue());
        }
        return rows;
    }

    // ------------------------------------------------------------------ CSV

    public String salesCsv(SessionUser u, ReportRange r, String ip) {
        requireAdmin(u);
        StringBuilder sb = new StringBuilder("﻿");   // BOM so Excel opens UTF-8 names correctly
        sb.append(Csv.row(List.of("Sale", "Date", "Time", "Customer", "Items", "Total", "Currency", "Payment", "Status", "Processed by")));
        for (List<Object> row : dao.salesCsv(r.getFrom(), r.getTo(), zone)) sb.append(Csv.row(row));
        audit.log(u.getId(), "REPORT_EXPORTED", "REPORT", null, "sales " + r.getLabel(), ip);
        return sb.toString();
    }

    public String bestSellersCsv(SessionUser u, ReportRange r, String ip) {
        requireAdmin(u);
        StringBuilder sb = new StringBuilder("﻿");
        sb.append(Csv.row(List.of("Product", "SKU", "Sales", "Units", "Revenue")));
        for (Row row : dao.bestSellers(r.getFrom(), r.getTo(), zone, 1000)) {
            sb.append(Csv.row(List.of(row.getLabel(), row.getSub(), row.getCount(), row.getUnits(), row.getAmount())));
        }
        audit.log(u.getId(), "REPORT_EXPORTED", "REPORT", null, "best sellers " + r.getLabel(), ip);
        return sb.toString();
    }

    public String inventoryCsv(SessionUser u, String ip) {
        requireAdmin(u);
        StringBuilder sb = new StringBuilder("﻿");
        sb.append(Csv.row(List.of("SKU", "Product", "Category", "Price", "On hand", "Reorder level", "Status", "Retail value")));
        for (List<Object> row : dao.inventoryCsv()) sb.append(Csv.row(row));
        audit.log(u.getId(), "REPORT_EXPORTED", "REPORT", null, "inventory", ip);
        return sb.toString();
    }

    private static void requireAdmin(SessionUser u) {
        if (u == null || !u.isAdmin()) throw new ForbiddenException("Administrator role required");
    }
}
