package edu.bjfu.senzhi.backend.module.community.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class ReportHandleRequest {
    @NotBlank(message = "请选择举报处理结果")
    private String action;

    @NotBlank(message = "请填写举报处理意见")
    @Size(max = 500, message = "处理意见不能超过 500 个字符")
    private String note;

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
