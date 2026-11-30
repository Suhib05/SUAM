package com.suam.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.Set;

/** A validated, inclusive date range for reports (max 366 days). */
public class ReportRange {

    public static final Set<String> PRESETS = Set.of("today", "7d", "30d", "month", "lastmonth", "year", "custom");
    private static final DateTimeFormatter LABEL = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);

    private final String preset;
    private final LocalDate from;
    private final LocalDate to;

    private ReportRange(String preset, LocalDate from, LocalDate to) {
        this.preset = preset;
        this.from = from;
        this.to = to;
    }

    public static ReportRange of(String preset, String fromRaw, String toRaw, LocalDate today) {
        String p = preset != null && PRESETS.contains(preset) ? preset : "30d";
        LocalDate f;
        LocalDate t = today;
        switch (p) {
            case "today" -> f = today;
            case "7d" -> f = today.minusDays(6);
            case "month" -> f = today.withDayOfMonth(1);
            case "lastmonth" -> {
                f = today.minusMonths(1).withDayOfMonth(1);
                t = f.with(TemporalAdjusters.lastDayOfMonth());
            }
            case "year" -> f = today.withDayOfYear(1);
            case "custom" -> {
                f = ListQuery.date(fromRaw);
                t = ListQuery.date(toRaw);
                if (f == null) f = today.minusDays(29);
                if (t == null || t.isAfter(today)) t = today;
                if (t.isBefore(f)) { LocalDate x = f; f = t; t = x; }
                if (ChronoUnit.DAYS.between(f, t) > 365) f = t.minusDays(365);
            }
            default -> f = today.minusDays(29);
        }
        return new ReportRange(p, f, t);
    }

    public String getPreset() { return preset; }
    public LocalDate getFrom() { return from; }
    public LocalDate getTo() { return to; }
    public long getDays() { return ChronoUnit.DAYS.between(from, to) + 1; }
    public String getLabel() {
        return from.equals(to) ? from.format(LABEL) : from.format(LABEL) + " – " + to.format(LABEL);
    }
    /** Query string for links/exports: "range=custom&from=…&to=…". */
    public String getQuery() {
        return "range=" + preset + ("custom".equals(preset) ? "&from=" + from + "&to=" + to : "");
    }
}
