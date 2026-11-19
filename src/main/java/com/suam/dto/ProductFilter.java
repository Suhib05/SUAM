package com.suam.dto;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Search / filter / sort / page options for the product list, parsed defensively from
 * query parameters. Unknown values fall back to defaults, so nothing user-typed ever
 * reaches SQL except through bound parameters.
 */
public class ProductFilter {

    public static final int PAGE_SIZE = 12;
    public static final Set<String> STATUSES = Set.of("all", "in", "low", "out", "attention", "inactive");
    public static final Set<String> SORTS = Set.of("name", "sku", "price", "stock", "newest");

    private String q = "";
    private Long categoryId;
    private String status = "all";
    private String sort = "name";
    private int page = 1;

    public static ProductFilter from(String q, String category, String status, String sort, String page) {
        ProductFilter f = new ProductFilter();
        if (q != null) {
            String t = q.strip();
            f.q = t.length() > 100 ? t.substring(0, 100) : t;
        }
        try {
            if (category != null && !category.isBlank()) {
                long id = Long.parseLong(category);
                f.categoryId = id > 0 ? id : null;
            }
        } catch (NumberFormatException ignored) {
            // keep null
        }
        if (status != null && STATUSES.contains(status)) f.status = status;
        if (sort != null && SORTS.contains(sort)) f.sort = sort;
        try {
            if (page != null) f.page = Math.max(1, Math.min(100_000, Integer.parseInt(page)));
        } catch (NumberFormatException ignored) {
            // keep 1
        }
        return f;
    }

    public String getQ() { return q; }
    public Long getCategoryId() { return categoryId; }
    public String getStatus() { return status; }
    public String getSort() { return sort; }
    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }
    public int getOffset() { return (page - 1) * PAGE_SIZE; }

    public boolean isFiltered() {
        return !q.isEmpty() || categoryId != null || !"all".equals(status);
    }

    /** Query string keeping search, category and sort, for the status chips. */
    public String getQueryWithoutStatus() {
        StringBuilder sb = new StringBuilder();
        if (!q.isEmpty()) sb.append("q=").append(URLEncoder.encode(q, StandardCharsets.UTF_8)).append('&');
        if (categoryId != null) sb.append("category=").append(categoryId).append('&');
        if (!"name".equals(sort)) sb.append("sort=").append(sort).append('&');
        return sb.toString();
    }

    /** Query string for this filter without the page number, for pagination links. */
    public String getQueryWithoutPage() {
        StringBuilder sb = new StringBuilder();
        if (!q.isEmpty()) sb.append("q=").append(URLEncoder.encode(q, StandardCharsets.UTF_8)).append('&');
        if (categoryId != null) sb.append("category=").append(categoryId).append('&');
        if (!"all".equals(status)) sb.append("status=").append(status).append('&');
        if (!"name".equals(sort)) sb.append("sort=").append(sort).append('&');
        return sb.toString();
    }
}
