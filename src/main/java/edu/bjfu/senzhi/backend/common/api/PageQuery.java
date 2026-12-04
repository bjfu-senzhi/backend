package edu.bjfu.senzhi.backend.common.api;

public class PageQuery {
    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private Integer page =  DEFAULT_PAGE;
    private Integer pageSize = DEFAULT_PAGE_SIZE;

    public int getSafePage() {
        return (page == null || page < 1) ? DEFAULT_PAGE : page;
    }

    public int getSafePageSize() {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    public int getOffset() {
        return (getSafePage() - 1) * getSafePageSize();
    }

    public int resolveValidPage(long total) {
        if (total <= 0) {
            return DEFAULT_PAGE;
        }
        int totalPages = (int) ((total + getSafePageSize() - 1) / getSafePageSize());
        return Math.min(getSafePage(), totalPages);
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }
}
