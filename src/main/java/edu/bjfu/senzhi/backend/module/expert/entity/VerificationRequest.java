package edu.bjfu.senzhi.backend.module.expert.entity;

import edu.bjfu.senzhi.backend.module.expert.enums.VerificationRequestStatus;
import java.time.LocalDateTime;

/** Persistence record for exp_verification_request. */
public class VerificationRequest {
    private Long id;
    private Long requesterUserId;
    private Long identifyResultId;
    private Long identifyTaskId;
    private String verificationKind;

    public Long getIdentifyTaskId() { return identifyTaskId; }
    public void setIdentifyTaskId(Long value) { identifyTaskId = value; }
    public String getVerificationKind() { return verificationKind; }
    public void setVerificationKind(String value) { verificationKind = value; }
    private Long observationId;
    private Long assignedExpertId;
    private VerificationRequestStatus status;
    private String requestNote;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long version;
    private Integer isDeleted;
    private LocalDateTime deletedAt;
    private Long deletedByUserId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRequesterUserId() { return requesterUserId; }
    public void setRequesterUserId(Long requesterUserId) { this.requesterUserId = requesterUserId; }

    public Long getIdentifyResultId() { return identifyResultId; }
    public void setIdentifyResultId(Long identifyResultId) { this.identifyResultId = identifyResultId; }

    public Long getObservationId() { return observationId; }
    public void setObservationId(Long observationId) { this.observationId = observationId; }

    public Long getAssignedExpertId() { return assignedExpertId; }
    public void setAssignedExpertId(Long assignedExpertId) { this.assignedExpertId = assignedExpertId; }

    public VerificationRequestStatus getStatus() { return status; }
    public void setStatus(VerificationRequestStatus status) { this.status = status; }

    public String getRequestNote() { return requestNote; }
    public void setRequestNote(String requestNote) { this.requestNote = requestNote; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer isDeleted) { this.isDeleted = isDeleted; }

    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }

    public Long getDeletedByUserId() { return deletedByUserId; }
    public void setDeletedByUserId(Long deletedByUserId) { this.deletedByUserId = deletedByUserId; }
}
