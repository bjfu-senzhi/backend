package edu.bjfu.senzhi.backend.module.org.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

public class ProjectQuery extends PageQuery {
    private Long orgId;
    private String keyword;
    private String status;

    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
