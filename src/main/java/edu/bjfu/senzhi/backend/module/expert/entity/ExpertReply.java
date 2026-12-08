package edu.bjfu.senzhi.backend.module.expert.entity;

import edu.bjfu.senzhi.backend.module.expert.enums.ExpertReplyType;
import java.time.LocalDateTime;

/** Persistence record for exp_reply. */
public class ExpertReply {
    private Long id;
    private Long questionId;
    private Long assignmentId;
    private Long authorUserId;
    private ExpertReplyType replyType;
    private String body;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }

    public Long getAssignmentId() { return assignmentId; }
    public void setAssignmentId(Long assignmentId) { this.assignmentId = assignmentId; }

    public Long getAuthorUserId() { return authorUserId; }
    public void setAuthorUserId(Long authorUserId) { this.authorUserId = authorUserId; }

    public ExpertReplyType getReplyType() { return replyType; }
    public void setReplyType(ExpertReplyType replyType) { this.replyType = replyType; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
