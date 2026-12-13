package edu.bjfu.senzhi.backend.module.audit.dto;

/** 前端提交的配置；apiKey 仅用于写入。 */
public class ApiConfigRequest {
    private String apiName;
    private String apiType;
    private String apiUrl;
    private String modelName;
    private String apiKey;
    private String callMode;
    private Integer enabled;
    private Integer timeoutMs;
    private Boolean clearApiKey;

    public String getApiName() { return apiName; }
    public void setApiName(String apiName) { this.apiName = apiName; }

    public String getApiType() { return apiType; }
    public void setApiType(String apiType) { this.apiType = apiType; }

    public String getApiUrl() { return apiUrl; }
    public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public String getCallMode() { return callMode; }
    public void setCallMode(String callMode) { this.callMode = callMode; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public Integer getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(Integer timeoutMs) { this.timeoutMs = timeoutMs; }

    public Boolean getClearApiKey() { return clearApiKey; }
    public void setClearApiKey(Boolean clearApiKey) { this.clearApiKey = clearApiKey; }
}
