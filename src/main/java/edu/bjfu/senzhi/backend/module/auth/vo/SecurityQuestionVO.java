package edu.bjfu.senzhi.backend.module.auth.vo;

/**
 * 密保问题视图对象（仅返回问题，绝不返回答案摘要）。
 */
public class SecurityQuestionVO {

    private String username;
    private String securityQuestion;

    public SecurityQuestionVO() {
    }

    public SecurityQuestionVO(String username, String securityQuestion) {
        this.username = username;
        this.securityQuestion = securityQuestion;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getSecurityQuestion() {
        return securityQuestion;
    }

    public void setSecurityQuestion(String securityQuestion) {
        this.securityQuestion = securityQuestion;
    }
}
