package edu.bjfu.senzhi.backend.module.community.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

public class PostQuery extends PageQuery {
    private String keyword;
    private String category;
    private String status;

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
