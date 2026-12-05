package edu.bjfu.senzhi.backend.module.auth.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * 启用/禁用账号请求。
 */
public class UpdateUserStatusRequest {

    @NotNull(message = "账号状态不能为空")
    @Min(value = 0, message = "账号状态只能为 0（禁用）或 1（正常）")
    @Max(value = 1, message = "账号状态只能为 0（禁用）或 1（正常）")
    private Integer status;

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
