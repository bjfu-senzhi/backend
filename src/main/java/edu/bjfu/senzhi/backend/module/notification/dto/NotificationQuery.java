package edu.bjfu.senzhi.backend.module.notification.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

public class NotificationQuery extends PageQuery {
    private String type;
    private Boolean read;
    private String keyword;

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Boolean getRead() { return read; }
    public void setRead(Boolean read) { this.read = read; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
}
