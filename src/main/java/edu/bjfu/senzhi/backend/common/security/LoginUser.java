package edu.bjfu.senzhi.backend.common.security;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class LoginUser implements Serializable{

    private static final long serialVersionUID = 1L;

    private final Long userId;
    private final String username;
    private final String realName;
    private final Set<String> roles;
    private final boolean superAdmin;
    private final Set<Long> orgIds;
    /**
     * 口令摘指纹（password_hash 的 SHA-256），用于检测会话建立后口令是否被修改。
     * 不含明文或可直接复用的摘要，仅作等值比较；密码重置/改密后旧会话据此失效。
     */
    private final String credentialStamp;

    public LoginUser(Long userId, String username, String realName) {
        this(userId, username, realName, Collections.emptySet(), false, Collections.emptySet(), null);
    }

    public LoginUser(Long userId, String username, String realName, Set<String> roles,  boolean superAdmin, Set<Long> orgIds) {
        this(userId, username, realName, roles, superAdmin, orgIds, null);
    }

    public LoginUser(Long userId, String username, String realName, Set<String> roles,
                     boolean superAdmin, Set<Long> orgIds, String credentialStamp) {
        this.userId = userId;
        this.username = username;
        this.realName = realName;
        this.roles = (roles == null || roles.isEmpty()) ? Collections.emptySet() : Collections.unmodifiableSet(new HashSet<>(roles));
        this.superAdmin = superAdmin;
        this.orgIds = (orgIds == null || orgIds.isEmpty()) ? Collections.emptySet() : Collections.unmodifiableSet(new  HashSet<>(orgIds));
        this.credentialStamp = credentialStamp;
    }

    public boolean hasRole(RoleCode roleCode) {
        if (roleCode == null) {
            return false;
        }
        return superAdmin ||  roles.contains(roleCode.getCode());
    }

    public boolean hasAnyRole(RoleCode... roleCodes) {
        if (superAdmin) {
            return true;
        }
        if (roleCodes == null || roleCodes.length == 0) {
            return false;
        }
        for (RoleCode roleCode : roleCodes) {
            if (roleCode != null && roles.contains(roleCode.getCode())) {
                return true;
            }
        }
        return false;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getRealName() {
        return realName;
    }

    public Set<String> getRoles() {
        return roles;
    }

    public boolean isSuperAdmin() {
        return superAdmin;
    }

    public Set<Long> getOrgIds() {
        return orgIds;
    }

    public String getCredentialStamp() {
        return credentialStamp;
    }
}
