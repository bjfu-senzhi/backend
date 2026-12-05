package edu.bjfu.senzhi.backend.module.taskplan.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

public class TaskQuery extends PageQuery {
    private Long projectId;
    private Long workAreaId;
    private Long zoneId;
    private Long executorId;
    private String executionType;
    private String status;
    private String priority;
    private String keyword;

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getWorkAreaId() { return workAreaId; }
    public void setWorkAreaId(Long workAreaId) { this.workAreaId = workAreaId; }
    public Long getZoneId() { return zoneId; }
    public void setZoneId(Long zoneId) { this.zoneId = zoneId; }
    public Long getExecutorId() { return executorId; }
    public void setExecutorId(Long executorId) { this.executorId = executorId; }
    public String getExecutionType() { return executionType; }
    public void setExecutionType(String executionType) { this.executionType = executionType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
}
