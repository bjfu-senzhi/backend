package edu.bjfu.senzhi.backend.module.audit.entity;

import java.time.LocalDateTime;

/**
 * 接口配置实体类。
 * 用来保存数据库 sys_api_config 表中的一条记录。
 */
public class ApiConfig {

    private Long id;

    private Integer hasApiKey;

    private String apiName;

    private String apiType;

    private String apiUrl;

    private String modelName;

    // 这里只保存加密后的密钥，不能保存明文密钥。
    private String apiKeyEncrypted;

    private String callMode;

    private Integer enabled;

    private Integer timeoutMs;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Long updatedBy;

    private Integer isDeleted;

    public Integer getHasApiKey() { return hasApiKey; }

    public void setHasApiKey(Integer hasApiKey) { this.hasApiKey = hasApiKey; }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getApiName() {
        return apiName;
    }

    public void setApiName(String apiName) {
        this.apiName = apiName;
    }

    public String getApiType() {
        return apiType;
    }

    public void setApiType(String apiType) {
        this.apiType = apiType;
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public String getApiKeyEncrypted() {
        return apiKeyEncrypted;
    }

    public void setApiKeyEncrypted(String apiKeyEncrypted) {
        this.apiKeyEncrypted = apiKeyEncrypted;
    }

    public String getCallMode() {
        return callMode;
    }

    public void setCallMode(String callMode) {
        this.callMode = callMode;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }

    public Integer getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(Integer timeoutMs) {
        this.timeoutMs = timeoutMs;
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

    public Long getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(Long updatedBy) {
        this.updatedBy = updatedBy;
    }

    public Integer getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Integer isDeleted) {
        this.isDeleted = isDeleted;
    }
}
