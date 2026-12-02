package com.stockman.util;

/**
 * Utility for calculating pagination values.
 */
public class PaginationUtil {

    private final int currentPage;
    private final int totalItems;
    private final int pageSize;
    private final int totalPages;
    private final int offset;

    public PaginationUtil(int currentPage, int totalItems, int pageSize) {
        this.pageSize = pageSize;
        this.totalItems = totalItems;
        this.totalPages = Math.max(1, (int) Math.ceil((double) totalItems / pageSize));
        this.currentPage = Math.max(1, Math.min(currentPage, this.totalPages));
        this.offset = (this.currentPage - 1) * pageSize;
    }

    public int getCurrentPage() { return currentPage; }
    public int getTotalItems() { return totalItems; }
    public int getPageSize() { return pageSize; }
    public int getTotalPages() { return totalPages; }
    public int getOffset() { return offset; }

    public boolean hasPrevious() { return currentPage > 1; }
    public boolean hasNext() { return currentPage < totalPages; }

    /** Returns the start of the visible page range (for rendering page numbers). */
    public int getStartPage() {
        int start = currentPage - 2;
        if (start < 1) start = 1;
        return start;
    }

    /** Returns the end of the visible page range. */
    public int getEndPage() {
        int end = getStartPage() + 4;
        if (end > totalPages) end = totalPages;
        return end;
    }

    /** Parses page number from request parameter, defaults to 1. */
    public static int parsePage(String pageParam) {
        if (pageParam == null || pageParam.isEmpty()) return 1;
        try {
            int p = Integer.parseInt(pageParam);
            return Math.max(1, p);
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
