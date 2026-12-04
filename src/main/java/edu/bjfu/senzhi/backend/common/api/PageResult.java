package edu.bjfu.senzhi.backend.common.api;

import java.io.Serializable;
import java.util.List;
import java.util.Collections;

public class PageResult<T> implements Serializable {
    private static final long serialVersionUID = 1L;

    private List<T> records;
    private long total;
    private int page;
    private int pageSize;
    private int totalPages;

    public PageResult() {}

    public PageResult(List<T> records, long total, int page, int pageSize, int totalPages) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.pageSize = pageSize;
        this.totalPages = totalPages;
    }

    public static <T> PageResult<T> of(List<T> records, long total, int page, int pageSize) {
        int safeSize = pageSize < 1 ? PageQuery.DEFAULT_PAGE_SIZE : pageSize;
        int safePage = page < 1 ? PageQuery.DEFAULT_PAGE : page;
        int calcTotalPages = total <= 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
        List<T> safeRecords = records == null ? Collections.emptyList() : records;
        return new PageResult<>(safeRecords, Math.max(total, 0L), safePage, safeSize, calcTotalPages);
    }

    public List<T> getRecords() {
        return records;
    }

    public void setRecords(List<T> records) {
        this.records = records;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }
}
