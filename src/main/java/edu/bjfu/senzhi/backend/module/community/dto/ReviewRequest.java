package edu.bjfu.senzhi.backend.module.community.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class ReviewRequest {
    @NotBlank(message = "请选择审核操作")
    private String action;

    @Size(max = 500, message = "审核意见不能超过 500 个字符")
    private String reason;

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
