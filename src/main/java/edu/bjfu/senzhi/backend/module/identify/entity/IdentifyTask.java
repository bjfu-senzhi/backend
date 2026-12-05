package edu.bjfu.senzhi.backend.module.identify.entity;

import java.time.LocalDateTime;

/**
 * 识别任务实体，对应表 ai_identify_task（M4 独享写入）。
 */
public class IdentifyTask {

    private Long id;
    private Long userId;
    private Long fileId;
    /** 见 IdentifyType。 */
    private String identifyType;
    /** 见 IdentifyStatus。 */
    private String status;
    /** 见 IdentifyEngine。 */
    private String engine;
    /** 是否模拟结果：1 模拟，0 真实接口。 */
    private Boolean mockFlag;
    /** 目标数量，仅 DRONE_COUNT 有值。 */
    private Integer targetCount;
    /** 重试来源任务 ID，首轮为空。 */
    private Long retryOfTaskId;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String errorMsg;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public String getIdentifyType() {
        return identifyType;
    }

    public void setIdentifyType(String identifyType) {
        this.identifyType = identifyType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getEngine() {
        return engine;
    }

    public void setEngine(String engine) {
        this.engine = engine;
    }

    public Boolean getMockFlag() {
        return mockFlag;
    }

    public void setMockFlag(Boolean mockFlag) {
        this.mockFlag = mockFlag;
    }

    public Integer getTargetCount() {
        return targetCount;
    }

    public void setTargetCount(Integer targetCount) {
        this.targetCount = targetCount;
    }

    public Long getRetryOfTaskId() {
        return retryOfTaskId;
    }

    public void setRetryOfTaskId(Long retryOfTaskId) {
        this.retryOfTaskId = retryOfTaskId;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public Integer getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Integer isDeleted) {
        this.isDeleted = isDeleted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
