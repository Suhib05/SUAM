package com.suam.dto;

import java.util.List;

/** One page of results plus the numbers the pagination bar needs. */
public class PageResult<T> {

    private final List<T> items;
    private final long total;
    private final int page;
    private final int pageSize;

    public PageResult(List<T> items, long total, int page, int pageSize) {
        this.items = items;
        this.total = total;
        this.page = page;
        this.pageSize = pageSize;
    }

    public List<T> getItems() { return items; }
    public long getTotal() { return total; }
    public int getPage() { return page; }
    public int getPageCount() { return (int) Math.max(1, (total + pageSize - 1) / pageSize); }
    public boolean isHasPrevious() { return page > 1; }
    public boolean isHasNext() { return page < getPageCount(); }
    public long getFirstItem() { return total == 0 ? 0 : (long) (page - 1) * pageSize + 1; }
    public long getLastItem() { return Math.min(total, (long) page * pageSize); }
}
