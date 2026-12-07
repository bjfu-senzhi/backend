package edu.bjfu.senzhi.backend.module.workarea.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 作业区/分区实体，对应表 field_work_area（M7 独享写入）。 */
public class WorkArea {
    private Long id;
    private Long orgId;
    private Long projectId;
    private Long parentId;
    private String areaNo;
    private String name;
    private String areaType;
    private BigDecimal centerLng;
    private BigDecimal centerLat;
    private BigDecimal radiusM;
    private String boundaryJson;
    private Long leaderId;
    private String habitat;
    private String focusSpecies;
    private String adminRegion;
    private String description;
    private Integer version;
    private String status;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public String getAreaNo() { return areaNo; }
    public void setAreaNo(String areaNo) { this.areaNo = areaNo; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAreaType() { return areaType; }
    public void setAreaType(String areaType) { this.areaType = areaType; }
    public BigDecimal getCenterLng() { return centerLng; }
    public void setCenterLng(BigDecimal centerLng) { this.centerLng = centerLng; }
    public BigDecimal getCenterLat() { return centerLat; }
    public void setCenterLat(BigDecimal centerLat) { this.centerLat = centerLat; }
    public BigDecimal getRadiusM() { return radiusM; }
    public void setRadiusM(BigDecimal radiusM) { this.radiusM = radiusM; }
    public String getBoundaryJson() { return boundaryJson; }
    public void setBoundaryJson(String boundaryJson) { this.boundaryJson = boundaryJson; }
    public Long getLeaderId() { return leaderId; }
    public void setLeaderId(Long leaderId) { this.leaderId = leaderId; }
    public String getHabitat() { return habitat; }
    public void setHabitat(String habitat) { this.habitat = habitat; }
    public String getFocusSpecies() { return focusSpecies; }
    public void setFocusSpecies(String focusSpecies) { this.focusSpecies = focusSpecies; }
    public String getAdminRegion() { return adminRegion; }
    public void setAdminRegion(String adminRegion) { this.adminRegion = adminRegion; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer isDeleted) { this.isDeleted = isDeleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
