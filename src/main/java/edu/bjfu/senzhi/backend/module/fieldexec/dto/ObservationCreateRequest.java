package edu.bjfu.senzhi.backend.module.fieldexec.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 现场观察记录创建/更新请求。
 *
 * <p>媒体文件通过 mediaFiles 传入，由服务端调用 M4 SampleWriteService 入库防重复计数，
 * 本模块不直接写 M4 的表。</p>
 */
public class ObservationCreateRequest {

    private Long id;
    private Long taskId;
    private String taskSnapshotVer;
    private Long zoneId;
    private Long siteId;
    private Long gpsCheckId;
    private Long unitId;

    private LocalDateTime observeAt;
    private String habitat;
    private Integer quantity;
    private String behaviorDesc;
    private String tentativeSpecies;
    private Long speciesId;

    private BigDecimal lng;
    private BigDecimal lat;
    /** 位置来源：GPS_SYSTEM/MAP_PICK/MANUAL/SIMULATED。 */
    private String source;

    /** 媒体样本文件列表（服务端经 SampleWriteService 转为样本ID）。 */
    private List<MediaFileCommand> mediaFiles;
    private Integer photoCount;
    private Integer audioCount;
    private String remark;

    /** 是否提交（false=保存草稿，true=提交进入验收流程）。 */
    private Boolean submit;

    /** 媒体文件项。 */
    public static class MediaFileCommand {
        private Long fileId;
        private String sampleType;
        private LocalDateTime collectedAt;
        private String remark;

        public Long getFileId() { return fileId; }
        public void setFileId(Long fileId) { this.fileId = fileId; }
        public String getSampleType() { return sampleType; }
        public void setSampleType(String sampleType) { this.sampleType = sampleType; }
        public LocalDateTime getCollectedAt() { return collectedAt; }
        public void setCollectedAt(LocalDateTime collectedAt) { this.collectedAt = collectedAt; }
        public String getRemark() { return remark; }
        public void setRemark(String remark) { this.remark = remark; }
    }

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
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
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
    public BigDecimal getLng() { return lng; }
    public void setLng(BigDecimal lng) { this.lng = lng; }
    public BigDecimal getLat() { return lat; }
    public void setLat(BigDecimal lat) { this.lat = lat; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public List<MediaFileCommand> getMediaFiles() { return mediaFiles; }
    public void setMediaFiles(List<MediaFileCommand> mediaFiles) { this.mediaFiles = mediaFiles; }
    public Integer getPhotoCount() { return photoCount; }
    public void setPhotoCount(Integer photoCount) { this.photoCount = photoCount; }
    public Integer getAudioCount() { return audioCount; }
    public void setAudioCount(Integer audioCount) { this.audioCount = audioCount; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Boolean getSubmit() { return submit; }
    public void setSubmit(Boolean submit) { this.submit = submit; }
}
