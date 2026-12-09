package edu.bjfu.senzhi.backend.module.expert.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertQuestionStatus;

public class ExpertQuestionQuery extends PageQuery {
    private ExpertQuestionStatus status;
    private String keyword;

    public ExpertQuestionStatus getStatus() { return status; }
    public void setStatus(ExpertQuestionStatus status) { this.status = status; }

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }

    public String getKeywordPattern() {
        if (keyword == null || keyword.trim().isEmpty()) {
            return null;
        }
        String literal = keyword.trim().replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + literal + "%";
    }
}
