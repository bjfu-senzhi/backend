package edu.bjfu.senzhi.backend.module.fieldexec.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 现场观察记录返回体。 */
public class ObservationVO {

    private Long id;
    private Long taskId;
    private String taskSnapshotVer;
    private Long zoneId;
    private Long siteId;
    private Long gpsCheckId;
    private Long executorId;
    private LocalDateTime observeAt;
    private String habitat;
    private Integer quantity;
    private String behaviorDesc;
    private String tentativeSpecies;
    private Long speciesId;
    private String identifyStatus;
    private BigDecimal lng;
    private BigDecimal lat;
    private String source;
    private List<Long> mediaSampleIds;
    private Integer photoCount;
    private Integer audioCount;
    private String status;
    private String statusName;
    private String remark;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public String getTaskSnapshotVer() { return taskSnapshotVer; }
    public void setTaskSnapshotVer(String taskSnapshotVer) { this.taskSnapshotVer = taskSnapshotVer; }
    public Long getZoneId() { return zoneId; }
    public void setZoneId(Long zoneId) { this.zoneId = zoneId; }
    public Long getSiteId() { return siteId; }
    public void setSiteId(Long siteId) { this.siteId = siteId; }
    public Long getGpsCheckId() { return gpsCheckId; }
    public void setGpsCheckId(Long gpsCheckId) { this.gpsCheckId = gpsCheckId; }
    public Long getExecutorId() { return executorId; }
    public void setExecutorId(Long executorId) { this.executorId = executorId; }
    public LocalDateTime getObserveAt() { return observeAt; }
    public void setObserveAt(LocalDateTime observeAt) { this.observeAt = observeAt; }
    public String getHabitat() { return habitat; }
    public void setHabitat(String habitat) { this.habitat = habitat; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public String getBehaviorDesc() { return behaviorDesc; }
    public void setBehaviorDesc(String behaviorDesc) { this.behaviorDesc = behaviorDesc; }
    public String getTentativeSpecies() { return tentativeSpecies; }
    public void setTentativeSpecies(String tentativeSpecies) { this.tentativeSpecies = tentativeSpecies; }
    public Long getSpeciesId() { return speciesId; }
    public void setSpeciesId(Long speciesId) { this.speciesId = speciesId; }
    public String getIdentifyStatus() { return identifyStatus; }
    public void setIdentifyStatus(String identifyStatus) { this.identifyStatus = identifyStatus; }
    public BigDecimal getLng() { return lng; }
    public void setLng(BigDecimal lng) { this.lng = lng; }
    public BigDecimal getLat() { return lat; }
    public void setLat(BigDecimal lat) { this.lat = lat; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public List<Long> getMediaSampleIds() { return mediaSampleIds; }
    public void setMediaSampleIds(List<Long> mediaSampleIds) { this.mediaSampleIds = mediaSampleIds; }
    public Integer getPhotoCount() { return photoCount; }
    public void setPhotoCount(Integer photoCount) { this.photoCount = photoCount; }
    public Integer getAudioCount() { return audioCount; }
    public void setAudioCount(Integer audioCount) { this.audioCount = audioCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getStatusName() { return statusName; }
    public void setStatusName(String statusName) { this.statusName = statusName; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
