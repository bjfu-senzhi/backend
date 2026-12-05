package edu.bjfu.senzhi.backend.module.fieldexec.dto;

/** 成果验收审核请求（管理者通过或退回需补正）。 */
public class AcceptanceReviewRequest {

    /** 目标状态：APPROVED 通过 / NEED_FIX 需补正 / REJECTED 驳回。 */
    private String status;
    /** 审核意见；退回或驳回时必填。 */
    private String opinion;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getOpinion() { return opinion; }
    public void setOpinion(String opinion) { this.opinion = opinion; }
}
