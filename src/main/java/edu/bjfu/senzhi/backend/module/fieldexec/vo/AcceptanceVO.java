package edu.bjfu.senzhi.backend.module.fieldexec.vo;

import java.time.LocalDateTime;

/** 成果验收返回体。 */
public class AcceptanceVO {

    private Long id;
    private Long taskId;
    private String taskSnapshotVer;
    private Long submitterId;
    private Long reviewerId;
    private String status;
    private String statusName;
    private LocalDateTime submitAt;
    private LocalDateTime reviewAt;
    private Boolean allRequiredSitesDone;
    private Boolean exceptionApproved;
    private Boolean materialComplete;
    private String opinion;
    private Long prevAcceptanceId;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public String getTaskSnapshotVer() { return taskSnapshotVer; }
    public void setTaskSnapshotVer(String taskSnapshotVer) { this.taskSnapshotVer = taskSnapshotVer; }
    public Long getSubmitterId() { return submitterId; }
    public void setSubmitterId(Long submitterId) { this.submitterId = submitterId; }
    public Long getReviewerId() { return reviewerId; }
    public void setReviewerId(Long reviewerId) { this.reviewerId = reviewerId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getStatusName() { return statusName; }
    public void setStatusName(String statusName) { this.statusName = statusName; }
    public LocalDateTime getSubmitAt() { return submitAt; }
    public void setSubmitAt(LocalDateTime submitAt) { this.submitAt = submitAt; }
    public LocalDateTime getReviewAt() { return reviewAt; }
    public void setReviewAt(LocalDateTime reviewAt) { this.reviewAt = reviewAt; }
    public Boolean getAllRequiredSitesDone() { return allRequiredSitesDone; }
    public void setAllRequiredSitesDone(Boolean allRequiredSitesDone) { this.allRequiredSitesDone = allRequiredSitesDone; }
    public Boolean getExceptionApproved() { return exceptionApproved; }
    public void setExceptionApproved(Boolean exceptionApproved) { this.exceptionApproved = exceptionApproved; }
    public Boolean getMaterialComplete() { return materialComplete; }
    public void setMaterialComplete(Boolean materialComplete) { this.materialComplete = materialComplete; }
    public String getOpinion() { return opinion; }
    public void setOpinion(String opinion) { this.opinion = opinion; }
    public Long getPrevAcceptanceId() { return prevAcceptanceId; }
    public void setPrevAcceptanceId(Long prevAcceptanceId) { this.prevAcceptanceId = prevAcceptanceId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
