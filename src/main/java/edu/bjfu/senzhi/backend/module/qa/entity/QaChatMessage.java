package edu.bjfu.senzhi.backend.module.qa.entity;

import java.time.LocalDateTime;

/**
 * 问答消息，对应表 qa_chat_message（M3 独享写入）。
 *
 * <p>role：USER 提问 / ASSISTANT 回答 / TRANSFER 转人工记录。
 * answerMode：MATCHED 命中知识库 / NO_MATCH 未命中；mockFlag=1 表示模板或模拟回答。</p>
 */
public class QaChatMessage {

    private Long id;
    private Long sessionId;
    private String role;
    private String content;
    private String answerMode;
    private Integer mockFlag;
    private Integer isDeleted;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getAnswerMode() { return answerMode; }
    public void setAnswerMode(String answerMode) { this.answerMode = answerMode; }

    public Integer getMockFlag() { return mockFlag; }
    public void setMockFlag(Integer mockFlag) { this.mockFlag = mockFlag; }

    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer isDeleted) { this.isDeleted = isDeleted; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
