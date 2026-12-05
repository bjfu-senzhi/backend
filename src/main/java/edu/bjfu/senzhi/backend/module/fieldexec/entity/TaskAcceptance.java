package edu.bjfu.senzhi.backend.module.fieldexec.entity;

import java.time.LocalDateTime;

/** 成果验收记录实体，对应表 field_task_acceptance（M8 独享写入）。 */
public class TaskAcceptance {

    private Long id;
    private Long taskId;
    private String taskSnapshotVer;
    private Long submitterId;
    private Long reviewerId;
    private Long unitId;

    private String status;
    private LocalDateTime submitAt;
    private LocalDateTime reviewAt;

    /** 全部必到点是否完成。 */
    private Integer allRequiredSitesDone;
    /** 是否已有管理者批准的例外结论。 */
    private Integer exceptionApproved;
    /** 材料是否齐全。 */
    private Integer materialComplete;

    private String opinion;
    /** 上一次验收记录ID，保留提交历史。 */
    private Long prevAcceptanceId;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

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
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getSubmitAt() { return submitAt; }
    public void setSubmitAt(LocalDateTime submitAt) { this.submitAt = submitAt; }
    public LocalDateTime getReviewAt() { return reviewAt; }
    public void setReviewAt(LocalDateTime reviewAt) { this.reviewAt = reviewAt; }
    public Integer getAllRequiredSitesDone() { return allRequiredSitesDone; }
    public void setAllRequiredSitesDone(Integer allRequiredSitesDone) { this.allRequiredSitesDone = allRequiredSitesDone; }
    public Integer getExceptionApproved() { return exceptionApproved; }
    public void setExceptionApproved(Integer exceptionApproved) { this.exceptionApproved = exceptionApproved; }
    public Integer getMaterialComplete() { return materialComplete; }
    public void setMaterialComplete(Integer materialComplete) { this.materialComplete = materialComplete; }
    public String getOpinion() { return opinion; }
    public void setOpinion(String opinion) { this.opinion = opinion; }
    public Long getPrevAcceptanceId() { return prevAcceptanceId; }
    public void setPrevAcceptanceId(Long prevAcceptanceId) { this.prevAcceptanceId = prevAcceptanceId; }
    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer isDeleted) { this.isDeleted = isDeleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
