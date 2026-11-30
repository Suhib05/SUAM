package com.suam.dto;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Validated list filters shared by the history pages (search text, status, date range, page).
 * Unknown values fall back to safe defaults, so raw request input never reaches SQL.
 */
public class ListQuery {

    private final String q;
    private final String status;
    private final LocalDate from;
    private final LocalDate to;
    private final Long refId;
    private final int page;
    private final int pageSize;

    private ListQuery(String q, String status, LocalDate from, LocalDate to, Long refId, int page, int pageSize) {
        this.q = q;
        this.status = status;
        this.from = from;
        this.to = to;
        this.refId = refId;
        this.page = page;
        this.pageSize = pageSize;
    }

    public static ListQuery of(String q, String status, Set<String> allowed, String defaultStatus,
                               String from, String to, String refId, String page, int pageSize) {
        String query = q == null ? null : q.strip();
        if (query != null && (query.isEmpty() || query.length() > 100)) {
            query = query.isEmpty() ? null : query.substring(0, 100);
        }
        String st = status != null && allowed.contains(status) ? status : defaultStatus;
        LocalDate f = date(from);
        LocalDate t = date(to);
        if (f != null && t != null && t.isBefore(f)) {
            LocalDate tmp = f;
            f = t;
            t = tmp;
        }
        Long ref = null;
        try {
            if (refId != null && !refId.isBlank()) ref = Long.parseLong(refId.strip());
            if (ref != null && ref <= 0) ref = null;
        } catch (NumberFormatException ignored) {
            ref = null;
        }
        int p = 1;
        try {
            if (page != null) p = Math.max(1, Math.min(10_000, Integer.parseInt(page)));
        } catch (NumberFormatException ignored) {
            p = 1;
        }
        return new ListQuery(query, st, f, t, ref, p, pageSize);
    }

    static LocalDate date(String raw) {
        if (raw == null || raw.length() != 10) return null;
        try {
            LocalDate d = LocalDate.parse(raw);
            return d.getYear() < 2000 || d.getYear() > 2100 ? null : d;
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public String getQ() { return q; }
    public String getStatus() { return status; }
    public LocalDate getFrom() { return from; }
    public LocalDate getTo() { return to; }
    public Long getRefId() { return refId; }
    public int getPage() { return page; }
    public int getPageSize() { return pageSize; }
    public int getOffset() { return (page - 1) * pageSize; }

    public boolean isFiltered() {
        return q != null || from != null || to != null || refId != null;
    }

    /** Current filters as a query string ending in '&', without the page (for pager links). */
    public String getQueryWithoutPage() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("q", q);
        m.put("status", status);
        m.put("from", from);
        m.put("to", to);
        m.put("ref", refId);
        StringBuilder sb = new StringBuilder();
        m.forEach((k, v) -> {
            if (v != null) sb.append(k).append('=').append(URLEncoder.encode(v.toString(), StandardCharsets.UTF_8)).append('&');
        });
        return sb.toString();
    }
}
