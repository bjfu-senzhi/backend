package edu.bjfu.senzhi.backend.module.taskplan.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/** 取消接收/拒收后重新分派执行人员。 */
public class TaskReassignRequest {
    @NotNull(message = "新执行人员不能为空")
    private Long executorId;

    @NotBlank(message = "重新分派原因不能为空")
    @Size(max = 500, message = "重新分派原因不能超过500个字符")
    private String reason;

    public Long getExecutorId() { return executorId; }
    public void setExecutorId(Long executorId) { this.executorId = executorId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
