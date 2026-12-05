package edu.bjfu.senzhi.backend.module.fieldexec.entity;

import java.time.LocalDateTime;

/** 无人机巡查架次实体，对应表 field_drone_sortie（M8 独享写入，加分项）。 */
public class DroneSortie {

    private Long id;
    private Long taskId;
    private Long zoneId;
    private String planVersion;
    private Long executorId;
    private Long unitId;
    private String sortieNo;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private String anomalyDesc;
    private String summary;
    private String imageFileIds;
    private String mediaSampleIds;
    private String status;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public Long getZoneId() { return zoneId; }
    public void setZoneId(Long zoneId) { this.zoneId = zoneId; }
    public String getPlanVersion() { return planVersion; }
    public void setPlanVersion(String planVersion) { this.planVersion = planVersion; }
    public Long getExecutorId() { return executorId; }
    public void setExecutorId(Long executorId) { this.executorId = executorId; }
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
    public String getSortieNo() { return sortieNo; }
    public void setSortieNo(String sortieNo) { this.sortieNo = sortieNo; }
    public LocalDateTime getStartAt() { return startAt; }
    public void setStartAt(LocalDateTime startAt) { this.startAt = startAt; }
    public LocalDateTime getEndAt() { return endAt; }
    public void setEndAt(LocalDateTime endAt) { this.endAt = endAt; }
    public String getAnomalyDesc() { return anomalyDesc; }
    public void setAnomalyDesc(String anomalyDesc) { this.anomalyDesc = anomalyDesc; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getImageFileIds() { return imageFileIds; }
    public void setImageFileIds(String imageFileIds) { this.imageFileIds = imageFileIds; }
    public String getMediaSampleIds() { return mediaSampleIds; }
    public void setMediaSampleIds(String mediaSampleIds) { this.mediaSampleIds = mediaSampleIds; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer isDeleted) { this.isDeleted = isDeleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
