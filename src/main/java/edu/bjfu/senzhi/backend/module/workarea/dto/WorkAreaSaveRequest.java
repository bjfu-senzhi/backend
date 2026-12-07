package edu.bjfu.senzhi.backend.module.workarea.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

public class WorkAreaSaveRequest {
    @NotNull(message = "projectId 不能为空")
    private Long projectId;
    private Long parentId;

    @Size(max = 50, message = "区域编号不能超过50个字符")
    private String areaNo;

    @NotBlank(message = "区域名称不能为空")
    @Size(max = 200, message = "区域名称不能超过200个字符")
    private String name;

    @NotBlank(message = "区域类型不能为空")
    private String areaType;

    private BigDecimal centerLng;
    private BigDecimal centerLat;
    private BigDecimal radiusM;
    private String boundaryJson;
    private Long leaderId;

    @Size(max = 300, message = "生境说明不能超过300个字符")
    private String habitat;

    @Size(max = 500, message = "重点动植物不能超过500个字符")
    private String focusSpecies;

    @Size(max = 200, message = "行政区划不能超过200个字符")
    private String adminRegion;

    @Size(max = 1000, message = "区域说明不能超过1000个字符")
    private String description;

    private String status;
    private Integer version;
    private Boolean allowOverlap;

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
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public Boolean getAllowOverlap() { return allowOverlap; }
    public void setAllowOverlap(Boolean allowOverlap) { this.allowOverlap = allowOverlap; }
}
