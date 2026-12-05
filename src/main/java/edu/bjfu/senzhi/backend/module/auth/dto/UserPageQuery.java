package edu.bjfu.senzhi.backend.module.auth.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

/**
 * 后台账号分页查询条件。
 */
public class UserPageQuery extends PageQuery {

    private String username;
    private String realName;
    /** 账号状态：1 正常，0 禁用；null 表示不过滤。 */
    private Integer status;
    /** 角色编码，如 SUPER_ADMIN；null 表示不过滤。 */
    private String roleCode;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public void setRoleCode(String roleCode) {
        this.roleCode = roleCode;
    }
}
