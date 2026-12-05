package edu.bjfu.senzhi.backend.module.qa.entity;

import java.time.LocalDateTime;

/**
 * 回答引用溯源，对应表 qa_answer_reference（M3 独享写入）。
 *
 * <p>refId 必须指向真实存在的 kg_entity 或物种，写入前在服务层校验，
 * 严禁生成不存在的引用条目。</p>
 */
public class QaAnswerReference {

    private Long id;
    private Long messageId;
    private String refType;
    private Long refId;
    private String refTitle;
    private String refUrl;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }

    public String getRefType() { return refType; }
    public void setRefType(String refType) { this.refType = refType; }

    public Long getRefId() { return refId; }
    public void setRefId(Long refId) { this.refId = refId; }

    public String getRefTitle() { return refTitle; }
    public void setRefTitle(String refTitle) { this.refTitle = refTitle; }

    public String getRefUrl() { return refUrl; }
    public void setRefUrl(String refUrl) { this.refUrl = refUrl; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
