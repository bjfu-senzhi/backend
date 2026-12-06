package edu.bjfu.senzhi.backend.module.qa.vo;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 一次问答的结果 VO。
 */
public class QaAnswerVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long sessionId;
    private Long userMsgId;
    private Long answerMsgId;
    private String question;
    private String answer;
    /** MATCHED / NO_MATCH。 */
    private String answerMode;
    /** true 表示模板或模拟回答，前端必须给出"模拟"标识。 */
    private Boolean mock;
    private List<Ref> refs = new ArrayList<>();
    private List<String> suggestions = new ArrayList<>();

    public static class Ref implements Serializable {
        private static final long serialVersionUID = 1L;
        private String refType;
        private Long refId;
        private String refTitle;
        private String refUrl;

        public Ref() {}

        public Ref(String refType, Long refId, String refTitle, String refUrl) {
            this.refType = refType;
            this.refId = refId;
            this.refTitle = refTitle;
            this.refUrl = refUrl;
        }

        public String getRefType() { return refType; }
        public void setRefType(String refType) { this.refType = refType; }

        public Long getRefId() { return refId; }
        public void setRefId(Long refId) { this.refId = refId; }

        public String getRefTitle() { return refTitle; }
        public void setRefTitle(String refTitle) { this.refTitle = refTitle; }

        public String getRefUrl() { return refUrl; }
        public void setRefUrl(String refUrl) { this.refUrl = refUrl; }
    }

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }

    public Long getUserMsgId() { return userMsgId; }
    public void setUserMsgId(Long userMsgId) { this.userMsgId = userMsgId; }

    public Long getAnswerMsgId() { return answerMsgId; }
    public void setAnswerMsgId(Long answerMsgId) { this.answerMsgId = answerMsgId; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }

    public String getAnswerMode() { return answerMode; }
    public void setAnswerMode(String answerMode) { this.answerMode = answerMode; }

    public Boolean getMock() { return mock; }
    public void setMock(Boolean mock) { this.mock = mock; }

    public List<Ref> getRefs() { return refs; }
    public void setRefs(List<Ref> refs) { this.refs = refs; }

    public List<String> getSuggestions() { return suggestions; }
    public void setSuggestions(List<String> suggestions) { this.suggestions = suggestions; }
}
