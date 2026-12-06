package edu.bjfu.senzhi.backend.module.org.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

public class MemberQuery extends PageQuery {
    private String keyword;
    private String duty;
    private String status;

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public String getDuty() { return duty; }
    public void setDuty(String duty) { this.duty = duty; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
