package edu.bjfu.senzhi.backend.module.taskplan.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class TaskPlanVO {
    private Long id;
    private String taskNo;
    private Long orgId;
    private String orgName;
    private Long projectId;
    private String projectName;
    private Long workAreaId;
    private String workAreaName;
    private Long zoneId;
    private String zoneName;
    private String name;
    private String executionType;
    private String executionTypeName;
    private String targetSpecies;
    private String objective;
    private String priority;
    private String priorityName;
    private Long leaderId;
    private Long executorId;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private String materialRequirement;
    private String taskBoundaryJson;
    private String surveyAreaJson;
    private BigDecimal takeoffLng;
    private BigDecimal takeoffLat;
    private String plannedRouteJson;
    private String imageRequirement;
    private String status;
    private String statusName;
    private String snapshotVersion;
    private String planJson;
    private Long publishedBy;
    private LocalDateTime publishedAt;
    private String cancelReason;
    private Long siteCount;
    private Long requiredSiteCount;
    private List<SurveySiteVO> sites;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String taskNo) { this.taskNo = taskNo; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public Long getWorkAreaId() { return workAreaId; }
    public void setWorkAreaId(Long workAreaId) { this.workAreaId = workAreaId; }
    public String getWorkAreaName() { return workAreaName; }
    public void setWorkAreaName(String workAreaName) { this.workAreaName = workAreaName; }
    public Long getZoneId() { return zoneId; }
    public void setZoneId(Long zoneId) { this.zoneId = zoneId; }
    public String getZoneName() { return zoneName; }
    public void setZoneName(String zoneName) { this.zoneName = zoneName; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getExecutionType() { return executionType; }
    public void setExecutionType(String executionType) { this.executionType = executionType; }
    public String getExecutionTypeName() { return executionTypeName; }
    public void setExecutionTypeName(String executionTypeName) { this.executionTypeName = executionTypeName; }
    public String getTargetSpecies() { return targetSpecies; }
    public void setTargetSpecies(String targetSpecies) { this.targetSpecies = targetSpecies; }
    public String getObjective() { return objective; }
    public void setObjective(String objective) { this.objective = objective; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getPriorityName() { return priorityName; }
    public void setPriorityName(String priorityName) { this.priorityName = priorityName; }
    public Long getLeaderId() { return leaderId; }
    public void setLeaderId(Long leaderId) { this.leaderId = leaderId; }
    public Long getExecutorId() { return executorId; }
    public void setExecutorId(Long executorId) { this.executorId = executorId; }
    public LocalDateTime getStartAt() { return startAt; }
    public void setStartAt(LocalDateTime startAt) { this.startAt = startAt; }
    public LocalDateTime getEndAt() { return endAt; }
    public void setEndAt(LocalDateTime endAt) { this.endAt = endAt; }
    public String getMaterialRequirement() { return materialRequirement; }
    public void setMaterialRequirement(String materialRequirement) { this.materialRequirement = materialRequirement; }
    public String getTaskBoundaryJson() { return taskBoundaryJson; }
    public void setTaskBoundaryJson(String taskBoundaryJson) { this.taskBoundaryJson = taskBoundaryJson; }
    public String getSurveyAreaJson() { return surveyAreaJson; }
    public void setSurveyAreaJson(String surveyAreaJson) { this.surveyAreaJson = surveyAreaJson; }
    public BigDecimal getTakeoffLng() { return takeoffLng; }
    public void setTakeoffLng(BigDecimal takeoffLng) { this.takeoffLng = takeoffLng; }
    public BigDecimal getTakeoffLat() { return takeoffLat; }
    public void setTakeoffLat(BigDecimal takeoffLat) { this.takeoffLat = takeoffLat; }
    public String getPlannedRouteJson() { return plannedRouteJson; }
    public void setPlannedRouteJson(String plannedRouteJson) { this.plannedRouteJson = plannedRouteJson; }
    public String getImageRequirement() { return imageRequirement; }
    public void setImageRequirement(String imageRequirement) { this.imageRequirement = imageRequirement; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getStatusName() { return statusName; }
    public void setStatusName(String statusName) { this.statusName = statusName; }
    public String getSnapshotVersion() { return snapshotVersion; }
    public void setSnapshotVersion(String snapshotVersion) { this.snapshotVersion = snapshotVersion; }
    public String getPlanJson() { return planJson; }
    public void setPlanJson(String planJson) { this.planJson = planJson; }
    public Long getPublishedBy() { return publishedBy; }
    public void setPublishedBy(Long publishedBy) { this.publishedBy = publishedBy; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String cancelReason) { this.cancelReason = cancelReason; }
    public Long getSiteCount() { return siteCount; }
    public void setSiteCount(Long siteCount) { this.siteCount = siteCount; }
    public Long getRequiredSiteCount() { return requiredSiteCount; }
    public void setRequiredSiteCount(Long requiredSiteCount) { this.requiredSiteCount = requiredSiteCount; }
    public List<SurveySiteVO> getSites() { return sites; }
    public void setSites(List<SurveySiteVO> sites) { this.sites = sites; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
