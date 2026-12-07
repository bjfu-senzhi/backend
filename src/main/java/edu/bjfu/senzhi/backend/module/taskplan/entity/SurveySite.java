package edu.bjfu.senzhi.backend.module.taskplan.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 任务计划点/样线实体，对应表 field_survey_site（M7 独享写入）。 */
public class SurveySite {
    private Long id;
    private Long taskId;
    private Integer seqNo;
    private String name;
    private String siteType;
    private BigDecimal lng;
    private BigDecimal lat;
    private String lineJson;
    private Integer requiredFlag;
    private BigDecimal radiusM;
    private Integer minPhotoCount;
    private String habitat;
    private String description;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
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
    public Integer getRequiredFlag() { return requiredFlag; }
    public void setRequiredFlag(Integer requiredFlag) { this.requiredFlag = requiredFlag; }
    public BigDecimal getRadiusM() { return radiusM; }
    public void setRadiusM(BigDecimal radiusM) { this.radiusM = radiusM; }
    public Integer getMinPhotoCount() { return minPhotoCount; }
    public void setMinPhotoCount(Integer minPhotoCount) { this.minPhotoCount = minPhotoCount; }
    public String getHabitat() { return habitat; }
    public void setHabitat(String habitat) { this.habitat = habitat; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer isDeleted) { this.isDeleted = isDeleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
