package edu.bjfu.senzhi.backend.module.fieldexec.dto;

import java.time.LocalDateTime;
import java.util.List;

/** 无人机架次创建/更新请求（加分项）。 */
public class DroneSortieRequest {

    private Long id;
    private Long taskId;
    private Long zoneId;
    private String planVersion;
    private Long unitId;
    private String sortieNo;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private String anomalyDesc;
    private String summary;
    /** 原始影像文件ID列表（不覆盖原图）。 */
    private List<Long> imageFileIds;
    /** 状态，缺省 DRAFT。 */
    private String status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public Long getZoneId() { return zoneId; }
    public void setZoneId(Long zoneId) { this.zoneId = zoneId; }
    public String getPlanVersion() { return planVersion; }
    public void setPlanVersion(String planVersion) { this.planVersion = planVersion; }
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
    public List<Long> getImageFileIds() { return imageFileIds; }
    public void setImageFileIds(List<Long> imageFileIds) { this.imageFileIds = imageFileIds; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
