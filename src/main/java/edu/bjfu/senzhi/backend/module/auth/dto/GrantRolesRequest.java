package edu.bjfu.senzhi.backend.module.auth.dto;

import javax.validation.constraints.NotNull;

import java.util.List;

/**
 * 角色授权请求（覆盖式：以本列表为最终角色集合）。
 */
public class GrantRolesRequest {

    @NotNull(message = "角色列表不能为空")
    private List<Long> roleIds;

    public List<Long> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<Long> roleIds) {
        this.roleIds = roleIds;
    }
}
