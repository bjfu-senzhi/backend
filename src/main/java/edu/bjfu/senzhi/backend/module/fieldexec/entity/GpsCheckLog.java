package edu.bjfu.senzhi.backend.module.fieldexec.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * GPS 到达核验日志实体，对应表 field_gps_check_log（M8 独享写入）。
 *
 * <p>红线：原始实测值（measure_*）与人工修正值（corrected_*）分别保存；
 * 人工补位不得标记为 GPS 实测，也不得仅凭修正值判定到达。</p>
 */
public class GpsCheckLog {

    private Long id;
    private Long taskId;
    private Long siteId;
    private Long executorId;
    private Long unitId;

    /** 原始实测经度 WGS84（不可被覆盖）。 */
    private BigDecimal measureLng;
    /** 原始实测纬度 WGS84（不可被覆盖）。 */
    private BigDecimal measureLat;
    private BigDecimal accuracyMeters;
    /** 设备返回的定位时间，非服务器时间。 */
    private LocalDateTime locateTime;
    private String coordinateSystem;

    /** 位置来源，见 LocationSource。 */
    private String source;
    /** 是否 GPS 实测：仅 GPS_SYSTEM 且未补位为 1。 */
    private Integer isGpsActual;

    /** 人工修正经度。 */
    private BigDecimal correctedLng;
    /** 人工修正纬度。 */
    private BigDecimal correctedLat;
    private Integer isManualOverride;
    private String overrideReason;

    private BigDecimal radiusMeters;
    private BigDecimal distanceMeters;
    private Integer inRange;
    /** 核验结果，见 GpsCheckResult。 */
    private String checkResult;
    private String exceptionStatus;

    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public Long getSiteId() { return siteId; }
    public void setSiteId(Long siteId) { this.siteId = siteId; }
    public Long getExecutorId() { return executorId; }
    public void setExecutorId(Long executorId) { this.executorId = executorId; }
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
    public BigDecimal getMeasureLng() { return measureLng; }
    public void setMeasureLng(BigDecimal measureLng) { this.measureLng = measureLng; }
    public BigDecimal getMeasureLat() { return measureLat; }
    public void setMeasureLat(BigDecimal measureLat) { this.measureLat = measureLat; }
    public BigDecimal getAccuracyMeters() { return accuracyMeters; }
    public void setAccuracyMeters(BigDecimal accuracyMeters) { this.accuracyMeters = accuracyMeters; }
    public LocalDateTime getLocateTime() { return locateTime; }
    public void setLocateTime(LocalDateTime locateTime) { this.locateTime = locateTime; }
    public String getCoordinateSystem() { return coordinateSystem; }
    public void setCoordinateSystem(String coordinateSystem) { this.coordinateSystem = coordinateSystem; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public Integer getIsGpsActual() { return isGpsActual; }
    public void setIsGpsActual(Integer isGpsActual) { this.isGpsActual = isGpsActual; }
    public BigDecimal getCorrectedLng() { return correctedLng; }
    public void setCorrectedLng(BigDecimal correctedLng) { this.correctedLng = correctedLng; }
    public BigDecimal getCorrectedLat() { return correctedLat; }
    public void setCorrectedLat(BigDecimal correctedLat) { this.correctedLat = correctedLat; }
    public Integer getIsManualOverride() { return isManualOverride; }
    public void setIsManualOverride(Integer isManualOverride) { this.isManualOverride = isManualOverride; }
    public String getOverrideReason() { return overrideReason; }
    public void setOverrideReason(String overrideReason) { this.overrideReason = overrideReason; }
    public BigDecimal getRadiusMeters() { return radiusMeters; }
    public void setRadiusMeters(BigDecimal radiusMeters) { this.radiusMeters = radiusMeters; }
    public BigDecimal getDistanceMeters() { return distanceMeters; }
    public void setDistanceMeters(BigDecimal distanceMeters) { this.distanceMeters = distanceMeters; }
    public Integer getInRange() { return inRange; }
    public void setInRange(Integer inRange) { this.inRange = inRange; }
    public String getCheckResult() { return checkResult; }
    public void setCheckResult(String checkResult) { this.checkResult = checkResult; }
    public String getExceptionStatus() { return exceptionStatus; }
    public void setExceptionStatus(String exceptionStatus) { this.exceptionStatus = exceptionStatus; }
    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer isDeleted) { this.isDeleted = isDeleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
