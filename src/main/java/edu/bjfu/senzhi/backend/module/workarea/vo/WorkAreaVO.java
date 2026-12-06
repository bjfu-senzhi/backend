package edu.bjfu.senzhi.backend.module.workarea.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class WorkAreaVO {
    private Long id;
    private Long orgId;
    private String orgName;
    private Long projectId;
    private String projectName;
    private Long parentId;
    private String parentName;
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
    private String statusName;
    private Long childCount;
    private Long taskCount;
    private List<WorkAreaVO> children;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public String getParentName() { return parentName; }
    public void setParentName(String parentName) { this.parentName = parentName; }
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
    public String getStatusName() { return statusName; }
    public void setStatusName(String statusName) { this.statusName = statusName; }
    public Long getChildCount() { return childCount; }
    public void setChildCount(Long childCount) { this.childCount = childCount; }
    public Long getTaskCount() { return taskCount; }
    public void setTaskCount(Long taskCount) { this.taskCount = taskCount; }
    public List<WorkAreaVO> getChildren() { return children; }
    public void setChildren(List<WorkAreaVO> children) { this.children = children; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
