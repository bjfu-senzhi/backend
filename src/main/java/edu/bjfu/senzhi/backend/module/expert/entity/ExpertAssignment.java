package edu.bjfu.senzhi.backend.module.expert.entity;

import edu.bjfu.senzhi.backend.module.expert.enums.ExpertAssignmentStatus;
import java.time.LocalDateTime;

/** Persistence record for exp_assignment. */
public class ExpertAssignment {
    private Long id;
    private Long questionId;
    private Long expertId;
    private Long assignedByUserId;
    private ExpertAssignmentStatus status;
    private LocalDateTime assignedAt;
    private LocalDateTime respondedAt;
    private String declineReason;
    private LocalDateTime completedAt;
    /** Read from the database-generated column. */
    private Long activeQuestionId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }

    public Long getExpertId() { return expertId; }
    public void setExpertId(Long expertId) { this.expertId = expertId; }

    public Long getAssignedByUserId() { return assignedByUserId; }
    public void setAssignedByUserId(Long assignedByUserId) { this.assignedByUserId = assignedByUserId; }

    public ExpertAssignmentStatus getStatus() { return status; }
    public void setStatus(ExpertAssignmentStatus status) { this.status = status; }

    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }

    public LocalDateTime getRespondedAt() { return respondedAt; }
    public void setRespondedAt(LocalDateTime respondedAt) { this.respondedAt = respondedAt; }

    public String getDeclineReason() { return declineReason; }
    public void setDeclineReason(String declineReason) { this.declineReason = declineReason; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public Long getActiveQuestionId() { return activeQuestionId; }
    public void setActiveQuestionId(Long activeQuestionId) { this.activeQuestionId = activeQuestionId; }
}
