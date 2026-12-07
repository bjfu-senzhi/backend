package edu.bjfu.senzhi.backend.module.workarea.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

public class WorkAreaQuery extends PageQuery {
    private Long projectId;
    private Long parentId;
    private String keyword;
    private String status;
    private String areaType;

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAreaType() { return areaType; }
    public void setAreaType(String areaType) { this.areaType = areaType; }
}
