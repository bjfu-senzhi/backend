package edu.bjfu.senzhi.backend.module.auth.entity;

import java.time.LocalDateTime;

/**
 * 用户与角色关联实体，对应表 sys_user_role（M1 独享写入）。
 */
public class SysUserRole {

    private Long id;
    private Long userId;
    private Long roleId;
    private Long grantedBy;
    private LocalDateTime grantedAt;
    private String remark;

    public SysUserRole() {
    }

    public SysUserRole(Long userId, Long roleId, Long grantedBy) {
        this.userId = userId;
        this.roleId = roleId;
        this.grantedBy = grantedBy;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public Long getGrantedBy() {
        return grantedBy;
    }

    public void setGrantedBy(Long grantedBy) {
        this.grantedBy = grantedBy;
    }

    public LocalDateTime getGrantedAt() {
        return grantedAt;
    }

    public void setGrantedAt(LocalDateTime grantedAt) {
        this.grantedAt = grantedAt;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
