package edu.bjfu.senzhi.backend.module.taskplan.vo;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/** M7 发布给 M8 的任务执行快照；现场执行应引用 version 与 planJson。 */
public class TaskExecutionSnapshot {
    private Long taskId;
    private String taskNo;
    private String snapshotVersion;
    private Long projectId;
    private Long orgId;
    private Long workAreaId;
    private Long zoneId;
    private String executionType;
    private String status;
    private Long executorId;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private String planJson;
    private List<SurveySiteVO> sites = Collections.emptyList();

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String taskNo) { this.taskNo = taskNo; }
    public String getSnapshotVersion() { return snapshotVersion; }
    public void setSnapshotVersion(String snapshotVersion) { this.snapshotVersion = snapshotVersion; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public Long getWorkAreaId() { return workAreaId; }
    public void setWorkAreaId(Long workAreaId) { this.workAreaId = workAreaId; }
    public Long getZoneId() { return zoneId; }
    public void setZoneId(Long zoneId) { this.zoneId = zoneId; }
    public String getExecutionType() { return executionType; }
    public void setExecutionType(String executionType) { this.executionType = executionType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getExecutorId() { return executorId; }
    public void setExecutorId(Long executorId) { this.executorId = executorId; }
    public LocalDateTime getStartAt() { return startAt; }
    public void setStartAt(LocalDateTime startAt) { this.startAt = startAt; }
    public LocalDateTime getEndAt() { return endAt; }
    public void setEndAt(LocalDateTime endAt) { this.endAt = endAt; }
    public String getPlanJson() { return planJson; }
    public void setPlanJson(String planJson) { this.planJson = planJson; }
    public List<SurveySiteVO> getSites() { return sites; }
    public void setSites(List<SurveySiteVO> sites) {
        this.sites = sites == null ? Collections.<SurveySiteVO>emptyList() : sites;
    }
}
