package edu.bjfu.senzhi.backend.module.identify.vo;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 识别任务视图对象。
 *
 * <p>mockFlag=true 时前端必须显著标注“模拟结果”，不得展示为真实模型推理。</p>
 */
public class IdentifyTaskVO {

    private Long id;
    private Long userId;
    private Long fileId;
    private String identifyType;
    private String identifyTypeName;
    private String status;
    private String statusName;
    private String engine;
    private String engineName;
    private Boolean mockFlag;
    private Integer targetCount;
    private Long retryOfTaskId;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String errorMsg;
    private LocalDateTime createdAt;
    private List<IdentifyResultVO> results;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFileId() {
        return fileId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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

    public String getIdentifyTypeName() {
        return identifyTypeName;
    }

    public void setIdentifyTypeName(String identifyTypeName) {
        this.identifyTypeName = identifyTypeName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatusName() {
        return statusName;
    }

    public void setStatusName(String statusName) {
        this.statusName = statusName;
    }

    public String getEngine() {
        return engine;
    }

    public void setEngine(String engine) {
        this.engine = engine;
    }

    public String getEngineName() {
        return engineName;
    }

    public void setEngineName(String engineName) {
        this.engineName = engineName;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<IdentifyResultVO> getResults() {
        return results;
    }

    public void setResults(List<IdentifyResultVO> results) {
        this.results = results;
    }
}
