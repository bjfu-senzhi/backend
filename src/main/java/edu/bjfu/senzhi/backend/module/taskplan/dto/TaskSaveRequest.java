package edu.bjfu.senzhi.backend.module.taskplan.dto;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class TaskSaveRequest {
    @NotNull(message = "projectId 不能为空")
    private Long projectId;

    @NotNull(message = "workAreaId 不能为空")
    private Long workAreaId;
    private Long zoneId;

    @NotBlank(message = "任务编号不能为空")
    @Size(max = 50, message = "任务编号不能超过50个字符")
    private String taskNo;

    @NotBlank(message = "任务名称不能为空")
    @Size(max = 200, message = "任务名称不能超过200个字符")
    private String name;

    @NotBlank(message = "执行方式不能为空")
    private String executionType;
    private String targetSpecies;
    private String objective;
    private String priority;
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

    @Valid
    private List<SiteRequest> sites;

    public static class SiteRequest {
        private Integer seqNo;
        @NotBlank(message = "计划点名称不能为空")
        private String name;
        private String siteType;
        private BigDecimal lng;
        private BigDecimal lat;
        private String lineJson;
        private Boolean required;
        private BigDecimal radiusM;
        private Integer minPhotoCount;
        private String habitat;
        private String description;

        public Integer getSeqNo() { return seqNo; }
        public void setSeqNo(Integer seqNo) { this.seqNo = seqNo; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getSiteType() { return siteType; }
        public void setSiteType(String siteType) { this.siteType = siteType; }
        public BigDecimal getLng() { return lng; }
        public void setLng(BigDecimal lng) { this.lng = lng; }
        public BigDecimal getLat() { return lat; }
        public void setLat(BigDecimal lat) { this.lat = lat; }
        public String getLineJson() { return lineJson; }
        public void setLineJson(String lineJson) { this.lineJson = lineJson; }
        public Boolean getRequired() { return required; }
        public void setRequired(Boolean required) { this.required = required; }
        public BigDecimal getRadiusM() { return radiusM; }
        public void setRadiusM(BigDecimal radiusM) { this.radiusM = radiusM; }
        public Integer getMinPhotoCount() { return minPhotoCount; }
        public void setMinPhotoCount(Integer minPhotoCount) { this.minPhotoCount = minPhotoCount; }
        public String getHabitat() { return habitat; }
        public void setHabitat(String habitat) { this.habitat = habitat; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getWorkAreaId() { return workAreaId; }
    public void setWorkAreaId(Long workAreaId) { this.workAreaId = workAreaId; }
    public Long getZoneId() { return zoneId; }
    public void setZoneId(Long zoneId) { this.zoneId = zoneId; }
    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String taskNo) { this.taskNo = taskNo; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getExecutionType() { return executionType; }
    public void setExecutionType(String executionType) { this.executionType = executionType; }
    public String getTargetSpecies() { return targetSpecies; }
    public void setTargetSpecies(String targetSpecies) { this.targetSpecies = targetSpecies; }
    public String getObjective() { return objective; }
    public void setObjective(String objective) { this.objective = objective; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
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
    public List<SiteRequest> getSites() { return sites; }
    public void setSites(List<SiteRequest> sites) { this.sites = sites; }
}
