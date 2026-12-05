package edu.bjfu.senzhi.backend.module.qa.vo;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 历史消息 VO（含引用溯源）。
 */
public class QaMessageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String role;
    private String content;
    private String answerMode;
    private Boolean mock;
    private LocalDateTime createdAt;
    private List<QaAnswerVO.Ref> refs = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getAnswerMode() { return answerMode; }
    public void setAnswerMode(String answerMode) { this.answerMode = answerMode; }

    public Boolean getMock() { return mock; }
    public void setMock(Boolean mock) { this.mock = mock; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public List<QaAnswerVO.Ref> getRefs() { return refs; }
    public void setRefs(List<QaAnswerVO.Ref> refs) { this.refs = refs; }
}
