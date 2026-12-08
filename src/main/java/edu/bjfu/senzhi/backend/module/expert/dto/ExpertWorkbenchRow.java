package edu.bjfu.senzhi.backend.module.expert.dto;

import edu.bjfu.senzhi.backend.module.expert.enums.ExpertAssignmentStatus;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertQuestionStatus;
import java.time.LocalDateTime;

/** Routing metadata for an offered or accepted assignment. */
public class ExpertWorkbenchRow {
    private Long questionId;
    private Long assignmentId;
    private ExpertQuestionStatus questionStatus;
    private ExpertAssignmentStatus assignmentStatus;
    private String requestedSpecialty;
    private LocalDateTime assignedAt;

    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }

    public Long getAssignmentId() { return assignmentId; }
    public void setAssignmentId(Long assignmentId) { this.assignmentId = assignmentId; }

    public ExpertQuestionStatus getQuestionStatus() { return questionStatus; }
    public void setQuestionStatus(ExpertQuestionStatus questionStatus) { this.questionStatus = questionStatus; }

    public ExpertAssignmentStatus getAssignmentStatus() { return assignmentStatus; }
    public void setAssignmentStatus(ExpertAssignmentStatus assignmentStatus) { this.assignmentStatus = assignmentStatus; }

    public String getRequestedSpecialty() { return requestedSpecialty; }
    public void setRequestedSpecialty(String requestedSpecialty) { this.requestedSpecialty = requestedSpecialty; }

    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }
}
