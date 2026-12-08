package edu.bjfu.senzhi.backend.module.expert.entity;

import edu.bjfu.senzhi.backend.module.expert.enums.ExpertQuestionStatus;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertQuestionVisibility;
import java.time.LocalDateTime;

/** Persistence record for exp_question. */
public class ExpertQuestion {
    private Long id;
    private Long requesterUserId;
    private Long requestedExpertId;
    private String requestedSpecialty;
    private String title;
    private String body;
    private Long observationId;
    private Long chatMessageId;
    private ExpertQuestionStatus status;
    private ExpertQuestionVisibility visibility;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long version;
    private LocalDateTime closedAt;
    private Integer isDeleted;
    private LocalDateTime deletedAt;
    private Long deletedByUserId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRequesterUserId() { return requesterUserId; }
    public void setRequesterUserId(Long requesterUserId) { this.requesterUserId = requesterUserId; }

    public Long getRequestedExpertId() { return requestedExpertId; }
    public void setRequestedExpertId(Long requestedExpertId) { this.requestedExpertId = requestedExpertId; }

    public String getRequestedSpecialty() { return requestedSpecialty; }
    public void setRequestedSpecialty(String requestedSpecialty) { this.requestedSpecialty = requestedSpecialty; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    public Long getObservationId() { return observationId; }
    public void setObservationId(Long observationId) { this.observationId = observationId; }

    public Long getChatMessageId() { return chatMessageId; }
    public void setChatMessageId(Long chatMessageId) { this.chatMessageId = chatMessageId; }

    public ExpertQuestionStatus getStatus() { return status; }
    public void setStatus(ExpertQuestionStatus status) { this.status = status; }

    public ExpertQuestionVisibility getVisibility() { return visibility; }
    public void setVisibility(ExpertQuestionVisibility visibility) { this.visibility = visibility; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }

    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer isDeleted) { this.isDeleted = isDeleted; }

    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }

    public Long getDeletedByUserId() { return deletedByUserId; }
    public void setDeletedByUserId(Long deletedByUserId) { this.deletedByUserId = deletedByUserId; }
}
