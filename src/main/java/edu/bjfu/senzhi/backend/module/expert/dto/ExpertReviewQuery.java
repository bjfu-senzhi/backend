package edu.bjfu.senzhi.backend.module.expert.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertApplicationStatus;
import edu.bjfu.senzhi.backend.module.expert.enums.VerificationRequestStatus;

public class ExpertReviewQuery extends PageQuery {
    private ExpertApplicationStatus applicationStatus;
    private VerificationRequestStatus verificationStatus;
    private String keyword;
    public ExpertApplicationStatus getApplicationStatus() { return applicationStatus; }
    public void setApplicationStatus(ExpertApplicationStatus value) { applicationStatus = value; }
    public VerificationRequestStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationRequestStatus value) { verificationStatus = value; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String value) { keyword = value; }
    public String getKeywordPattern() {
        return keyword == null || keyword.trim().isEmpty() ? null
                : "%" + keyword.trim().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
