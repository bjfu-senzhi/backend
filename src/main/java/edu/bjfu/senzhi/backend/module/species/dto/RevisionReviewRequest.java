package edu.bjfu.senzhi.backend.module.species.dto;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 审核修订请求：approve=true 通过并回写，false 驳回。
 */
public class RevisionReviewRequest {

    @NotNull(message = "请指定审核结果")
    private Boolean approve;

    @Size(max = 255, message = "审核意见长度不能超过 255")
    private String comment;

    public Boolean getApprove() {
        return approve;
    }

    public void setApprove(Boolean approve) {
        this.approve = approve;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
