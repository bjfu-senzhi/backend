package edu.bjfu.senzhi.backend.module.taskplan.vo;

import java.math.BigDecimal;

public class SurveySiteVO {
    private Long id;
    private Long taskId;
    private Integer seqNo;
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
