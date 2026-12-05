package edu.bjfu.senzhi.backend.module.sample.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;

/**
 * 保存样本请求（“保存观察”）。
 *
 * <p>幂等约定：同一 fileId 重复提交不会产生第二条样本，接口直接返回已存在的样本 ID。</p>
 */
public class SampleCreateRequest {

    @NotNull(message = "文件ID不能为空")
    @Min(value = 1, message = "文件ID不合法")
    private Long fileId;

    /** 关联物种；为空即“待鉴定”。 */
    @Min(value = 1, message = "物种ID不合法")
    private Long speciesId;

    /** IMAGE / AUDIO。 */
    @NotBlank(message = "样本介质类型不能为空")
    private String sampleType;

    /** UPLOAD / IDENTIFY / OBSERVATION，缺省 UPLOAD。 */
    private String sourceType;

    /** sourceType=IDENTIFY 时的来源识别任务。 */
    private Long identifyTaskId;

    /** sourceType=OBSERVATION 时的来源现场观察（M8）。 */
    private Long observationId;

    /** 观察/拍摄人，缺省为当前登录用户。 */
    private Long observerId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime collectedAt;

    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;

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
}
