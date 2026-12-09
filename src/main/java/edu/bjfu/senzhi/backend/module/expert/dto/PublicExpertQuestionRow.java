package edu.bjfu.senzhi.backend.module.expert.dto;

import java.time.LocalDateTime;

/** Public text candidate to sanitize before presenting it to a caller. */
public class PublicExpertQuestionRow {
    private Long id;
    private String title;
    private String body;
    private String answerBody;
    private LocalDateTime createdAt;
    private LocalDateTime closedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    public String getAnswerBody() { return answerBody; }
    public void setAnswerBody(String answerBody) { this.answerBody = answerBody; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
}
