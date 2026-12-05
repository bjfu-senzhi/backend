package edu.bjfu.senzhi.backend.module.sample.dto;

import java.time.LocalDateTime;

/**
 * 供 M8（现场观察）等外部模块调用的样本写入命令。
 *
 * <p>该对象由 SampleWriteService 接收，避免其他模块直接接触 bio_species_sample 的 Mapper。</p>
 */
public class SampleWriteCommand {

    private Long fileId;
    private Long speciesId;
    private String sampleType;
    private String sourceType;
    private Long identifyTaskId;
    private Long observationId;
    private Long observerId;
    private LocalDateTime collectedAt;
    private String remark;
    /** 操作人（当前登录用户）。 */
    private Long operatorId;

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public String getSampleType() {
        return sampleType;
    }

    public void setSampleType(String sampleType) {
        this.sampleType = sampleType;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public Long getIdentifyTaskId() {
        return identifyTaskId;
    }

    public void setIdentifyTaskId(Long identifyTaskId) {
        this.identifyTaskId = identifyTaskId;
    }

    public Long getObservationId() {
        return observationId;
    }

    public void setObservationId(Long observationId) {
        this.observationId = observationId;
    }

    public Long getObserverId() {
        return observerId;
    }

    public void setObserverId(Long observerId) {
        this.observerId = observerId;
    }

    public LocalDateTime getCollectedAt() {
        return collectedAt;
    }

    public void setCollectedAt(LocalDateTime collectedAt) {
        this.collectedAt = collectedAt;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }
}
