package edu.bjfu.senzhi.backend.module.auth.service.impl;

import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.module.auth.entity.SysRole;
import edu.bjfu.senzhi.backend.module.auth.entity.SysUser;
import edu.bjfu.senzhi.backend.module.auth.enums.UserStatus;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserMapper;
import edu.bjfu.senzhi.backend.module.auth.service.UserQueryService;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * {@link UserQueryService} 实现。
 *
 * <p>{@code orgIds} 依赖 M7 的 {@code org_member}，本期固定返回空集合，
 * 待 M7 提供 {@code OrgMembershipQueryService} 后接入。</p>
 */
@Service("userQueryService")
public class UserQueryServiceImpl implements UserQueryService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;

    public UserQueryServiceImpl(SysUserMapper userMapper, SysRoleMapper roleMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
    }

    @Override
    public LoginUser getLoginUser(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser user = userMapper.selectById(userId);
        if (!isUsable(user)) {
            return null;
        }
        List<SysRole> roles = roleMapper.selectByUserId(userId);
        Set<String> roleCodes = new LinkedHashSet<>();
        boolean superAdmin = false;
        if (roles != null) {
            for (SysRole role : roles) {
                if (role == null || role.getRoleCode() == null) {
                    continue;
                }
                roleCodes.add(role.getRoleCode());
                if (role.isSuperAdminRole()) {
                    superAdmin = true;
                }
            }
        }
        return new LoginUser(user.getId(), user.getUsername(), user.getRealName(),
                roleCodes, superAdmin, Collections.emptySet(), credentialStamp(user.getPasswordHash()));
    }

    @Override
    public Set<String> findRoleCodes(Long userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        List<SysRole> roles = roleMapper.selectByUserId(userId);
        if (roles == null || roles.isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> roleCodes = new LinkedHashSet<>();
        for (SysRole role : roles) {
            if (role != null && role.getRoleCode() != null) {
                roleCodes.add(role.getRoleCode());
            }
        }
        return roleCodes;
    }

    @Override
    public boolean isEnabledUser(Long userId) {
        if (userId == null) {
            return false;
        }
        return isUsable(userMapper.selectById(userId));
    }

    @Override
    public boolean isActiveSuperAdmin(Long userId) {
        if (!isEnabledUser(userId)) {
            return false;
        }
        List<SysRole> roles = roleMapper.selectByUserId(userId);
        if (roles == null) {
            return false;
        }
        for (SysRole role : roles) {
            if (role != null && role.isSuperAdminRole()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 由口令摘要派生的不可逆指纹，用于判断会话建立后口令是否被修改。
     */
    private static String credentialStamp(String passwordHash) {
        if (passwordHash == null || passwordHash.isEmpty()) {
            return null;
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(passwordHash.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    private static boolean isUsable(SysUser user) {
        return user != null
                && (user.getIsDeleted() == null || user.getIsDeleted() == 0)
                && user.getStatus() != null
                && user.getStatus() == UserStatus.ENABLED.getCode();
    }
}
