package com.campusdrive.portal.dto;

import java.util.List;

public class PageResponse<T> {
    private final List<T> items;
    private final int page;
    private final int size;
    private final long totalItems;
    private final int totalPages;
    private final String sortBy;
    private final String sortDir;

    public PageResponse(List<T> items, int page, int size, long totalItems, int totalPages, String sortBy, String sortDir) {
        this.items = items;
        this.page = page;
        this.size = size;
        this.totalItems = totalItems;
        this.totalPages = totalPages;
        this.sortBy = sortBy;
        this.sortDir = sortDir;
    }

    public List<T> getItems() { return items; }
    public int getPage() { return page; }
    public int getSize() { return size; }
    public long getTotalItems() { return totalItems; }
    public int getTotalPages() { return totalPages; }
    public String getSortBy() { return sortBy; }
    public String getSortDir() { return sortDir; }
}
