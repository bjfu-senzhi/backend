package edu.bjfu.senzhi.backend.module.fieldexec.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * GPS 到达核验请求（移动端上报定位）。
 *
 * <p>坐标统一 WGS84 十进制度，保留 6 位小数；必须携带定位来源、精度与时间。
 * 人工补位时填 correctedLng/correctedLat 与 overrideReason，原始实测值照常上报不得省略。</p>
 */
public class GpsCheckRequest {

    private Long taskId;
    private Long siteId;

    /** 原始实测经度 WGS84。 */
    private BigDecimal lng;
    /** 原始实测纬度 WGS84。 */
    private BigDecimal lat;
    /** 定位精度（米）。 */
    private BigDecimal accuracyMeters;
    /** 设备返回的定位时间。 */
    private LocalDateTime locateTime;
    /** 坐标系，只允许 WGS84（缺省按 WGS84）。 */
    private String coordinateSystem;
    /** 位置来源，见 LocationSource：GPS_SYSTEM/MAP_PICK/MANUAL/SIMULATED。 */
    private String source;

    /** 计划点到达半径（米，30~300）。实际项目应由任务快照下发，此处允许携带用于自测。 */
    private BigDecimal radiusMeters;
    /** 计划点坐标（用于算距离）。实际项目应由 M7 任务快照提供，此处允许携带用于自测。 */
    private BigDecimal siteLng;
    private BigDecimal siteLat;

    /** 是否人工补位。 */
    private Boolean manualOverride;
    /** 人工修正经度。 */
    private BigDecimal correctedLng;
    /** 人工修正纬度。 */
    private BigDecimal correctedLat;
    /** 补位原因（补位时必填）。 */
    private String overrideReason;

    private Long unitId;

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public Long getSiteId() { return siteId; }
    public void setSiteId(Long siteId) { this.siteId = siteId; }
    public BigDecimal getLng() { return lng; }
    public void setLng(BigDecimal lng) { this.lng = lng; }
    public BigDecimal getLat() { return lat; }
    public void setLat(BigDecimal lat) { this.lat = lat; }
    public BigDecimal getAccuracyMeters() { return accuracyMeters; }
    public void setAccuracyMeters(BigDecimal accuracyMeters) { this.accuracyMeters = accuracyMeters; }
    public LocalDateTime getLocateTime() { return locateTime; }
    public void setLocateTime(LocalDateTime locateTime) { this.locateTime = locateTime; }
    public String getCoordinateSystem() { return coordinateSystem; }
    public void setCoordinateSystem(String coordinateSystem) { this.coordinateSystem = coordinateSystem; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public BigDecimal getRadiusMeters() { return radiusMeters; }
    public void setRadiusMeters(BigDecimal radiusMeters) { this.radiusMeters = radiusMeters; }
    public BigDecimal getSiteLng() { return siteLng; }
    public void setSiteLng(BigDecimal siteLng) { this.siteLng = siteLng; }
    public BigDecimal getSiteLat() { return siteLat; }
    public void setSiteLat(BigDecimal siteLat) { this.siteLat = siteLat; }
    public Boolean getManualOverride() { return manualOverride; }
    public void setManualOverride(Boolean manualOverride) { this.manualOverride = manualOverride; }
    public BigDecimal getCorrectedLng() { return correctedLng; }
    public void setCorrectedLng(BigDecimal correctedLng) { this.correctedLng = correctedLng; }
    public BigDecimal getCorrectedLat() { return correctedLat; }
    public void setCorrectedLat(BigDecimal correctedLat) { this.correctedLat = correctedLat; }
    public String getOverrideReason() { return overrideReason; }
    public void setOverrideReason(String overrideReason) { this.overrideReason = overrideReason; }
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
}
