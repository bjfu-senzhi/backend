package edu.bjfu.senzhi.backend.module.community.entity;

import edu.bjfu.senzhi.backend.module.community.enums.ReviewAction;

import java.time.LocalDateTime;

public class ContentReview {
    private Long id;
    private String targetType;
    private Long targetId;
    private String targetTitle;
    private String action;
    private String beforeStatus;
    private String afterStatus;
    private String reason;
    private Long operatorId;
    private String operatorName;
    private LocalDateTime createdAt;

    public String getActionName() {
        ReviewAction value = ReviewAction.fromCode(action);
        return value == null ? action : value.getDisplayName();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }
    public String getTargetTitle() { return targetTitle; }
    public void setTargetTitle(String targetTitle) { this.targetTitle = targetTitle; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getBeforeStatus() { return beforeStatus; }
    public void setBeforeStatus(String beforeStatus) { this.beforeStatus = beforeStatus; }
    public String getAfterStatus() { return afterStatus; }
    public void setAfterStatus(String afterStatus) { this.afterStatus = afterStatus; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(Long operatorId) { this.operatorId = operatorId; }
    public String getOperatorName() { return operatorName; }
    public void setOperatorName(String operatorName) { this.operatorName = operatorName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
