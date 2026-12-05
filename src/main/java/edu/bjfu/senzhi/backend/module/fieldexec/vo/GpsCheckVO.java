package edu.bjfu.senzhi.backend.module.fieldexec.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** GPS 核验结果返回体。 */
public class GpsCheckVO {

    private Long id;
    private Long taskId;
    private Long siteId;
    /** 核验结果码，见 GpsCheckResult。 */
    private String checkResult;
    private String checkResultName;
    /** 是否在到达半径内。 */
    private Boolean inRange;
    private BigDecimal distanceMeters;
    private BigDecimal radiusMeters;
    /** 是否 GPS 实测（人工补位恒为 false）。 */
    private Boolean gpsActual;
    private Boolean manualOverride;
    /** 位置来源与名称。 */
    private String source;
    private String sourceName;
    /** 展示用坐标（补位时取修正值，否则取原始实测值）。 */
    private BigDecimal lng;
    private BigDecimal lat;
    private String coordinateSystem;
    private LocalDateTime locateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public Long getSiteId() { return siteId; }
    public void setSiteId(Long siteId) { this.siteId = siteId; }
    public String getCheckResult() { return checkResult; }
    public void setCheckResult(String checkResult) { this.checkResult = checkResult; }
    public String getCheckResultName() { return checkResultName; }
    public void setCheckResultName(String checkResultName) { this.checkResultName = checkResultName; }
    public Boolean getInRange() { return inRange; }
    public void setInRange(Boolean inRange) { this.inRange = inRange; }
    public BigDecimal getDistanceMeters() { return distanceMeters; }
    public void setDistanceMeters(BigDecimal distanceMeters) { this.distanceMeters = distanceMeters; }
    public BigDecimal getRadiusMeters() { return radiusMeters; }
    public void setRadiusMeters(BigDecimal radiusMeters) { this.radiusMeters = radiusMeters; }
    public Boolean getGpsActual() { return gpsActual; }
    public void setGpsActual(Boolean gpsActual) { this.gpsActual = gpsActual; }
    public Boolean getManualOverride() { return manualOverride; }
    public void setManualOverride(Boolean manualOverride) { this.manualOverride = manualOverride; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }
    public BigDecimal getLng() { return lng; }
    public void setLng(BigDecimal lng) { this.lng = lng; }
    public BigDecimal getLat() { return lat; }
    public void setLat(BigDecimal lat) { this.lat = lat; }
    public String getCoordinateSystem() { return coordinateSystem; }
    public void setCoordinateSystem(String coordinateSystem) { this.coordinateSystem = coordinateSystem; }
    public LocalDateTime getLocateTime() { return locateTime; }
    public void setLocateTime(LocalDateTime locateTime) { this.locateTime = locateTime; }
}
