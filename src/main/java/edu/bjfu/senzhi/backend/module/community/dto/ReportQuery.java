package edu.bjfu.senzhi.backend.module.community.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

public class ReportQuery extends PageQuery {
    private String status;
    private String targetType;
    private String keyword;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
}
