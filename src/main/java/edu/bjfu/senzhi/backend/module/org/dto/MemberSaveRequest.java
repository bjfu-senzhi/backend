package edu.bjfu.senzhi.backend.module.org.dto;

import javax.validation.constraints.NotNull;

public class MemberSaveRequest {
    @NotNull(message = "userId 不能为空")
    private Long userId;
    private String duty;
    private String status;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getDuty() { return duty; }
    public void setDuty(String duty) { this.duty = duty; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
