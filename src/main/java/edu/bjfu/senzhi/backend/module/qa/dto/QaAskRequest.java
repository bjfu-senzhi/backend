package edu.bjfu.senzhi.backend.module.qa.dto;

/**
 * 提问请求。
 */
public class QaAskRequest {

    /** 续问的会话ID，为空则新建会话。 */
    private Long sessionId;
    /** 用户问题。 */
    private String question;

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
}
