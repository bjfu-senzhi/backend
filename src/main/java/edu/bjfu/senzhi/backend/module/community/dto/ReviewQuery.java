package edu.bjfu.senzhi.backend.module.community.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

public class ReviewQuery extends PageQuery {
    private String targetType;
    private String action;
    private String keyword;

    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
}
