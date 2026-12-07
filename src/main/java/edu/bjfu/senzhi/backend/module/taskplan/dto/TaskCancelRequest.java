package edu.bjfu.senzhi.backend.module.taskplan.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/** 取消尚未开始执行的任务。 */
public class TaskCancelRequest {
    @NotBlank(message = "取消原因不能为空")
    @Size(max = 500, message = "取消原因不能超过500个字符")
    private String reason;

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
