package edu.bjfu.senzhi.backend.module.auth.entity;

import java.time.LocalDateTime;

/**
 * 系统角色实体，对应表 sys_role（M1 独享写入）。
 */
public class SysRole {

    private Long id;
    /** 角色编码，见 RoleCode。 */
    private String roleCode;
    private String roleName;
    /** 是否超级管理员角色：1 是，0 否。 */
    private Integer isSuperAdmin;
    /** 默认数据范围，见 DataScope。 */
    private String dataScope;
    private String description;
    /** 角色状态：1 启用，0 停用。 */
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public boolean isSuperAdminRole() {
        return isSuperAdmin != null && isSuperAdmin == 1;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public void setRoleCode(String roleCode) {
        this.roleCode = roleCode;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public Integer getIsSuperAdmin() {
        return isSuperAdmin;
    }

    public void setIsSuperAdmin(Integer isSuperAdmin) {
        this.isSuperAdmin = isSuperAdmin;
    }

    public String getDataScope() {
        return dataScope;
    }

    public void setDataScope(String dataScope) {
        this.dataScope = dataScope;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
