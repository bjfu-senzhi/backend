package edu.bjfu.senzhi.backend.module.auth.support;

import edu.bjfu.senzhi.backend.module.auth.dto.UserPageQuery;
import edu.bjfu.senzhi.backend.module.auth.entity.SysRole;
import edu.bjfu.senzhi.backend.module.auth.entity.SysUser;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserMapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * {@link SysUserMapper} 的内存实现，仅用于单元测试。
 */
public class InMemorySysUserMapper implements SysUserMapper {

    private final AuthStore store;

    public InMemorySysUserMapper(AuthStore store) {
        this.store = store;
    }

    @Override
    public SysUser selectById(Long id) {
        SysUser user = store.users.get(id);
        return (user == null || deleted(user)) ? null : user;
    }

    @Override
    public SysUser selectByUsername(String username) {
        return store.users.values().stream()
                .filter(u -> !deleted(u) && u.getUsername().equals(username))
                .findFirst().orElse(null);
    }

    @Override
    public SysUser selectByEmail(String email) {
        if (email == null) {
            return null;
        }
        return store.users.values().stream()
                .filter(u -> !deleted(u) && email.equals(u.getEmail()))
                .findFirst().orElse(null);
    }

    @Override
    public int insert(SysUser user) {
        if (user.getId() == null) {
            user.setId(store.nextUserSeq());
        }
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        if (user.getIsDeleted() == null) {
            user.setIsDeleted(0);
        }
        store.users.put(user.getId(), user);
        return 1;
    }

    @Override
    public int updateProfile(SysUser user) {
        SysUser current = selectById(user.getId());
        if (current == null) {
            return 0;
        }
        current.setRealName(user.getRealName());
        current.setEmail(user.getEmail());
        current.setPhone(user.getPhone());
        current.setAvatarFileId(user.getAvatarFileId());
        return 1;
    }

    @Override
    public int updatePassword(Long userId, String passwordHash) {
        SysUser current = selectById(userId);
        if (current == null) {
            return 0;
        }
        current.setPasswordHash(passwordHash);
        return 1;
    }

    @Override
    public int updateStatus(Long userId, Integer status) {
        SysUser current = selectById(userId);
        if (current == null) {
            return 0;
        }
        current.setStatus(status);
        return 1;
    }

    @Override
    public int touchLastLoginAt(Long userId, LocalDateTime lastLoginAt) {
        SysUser current = selectById(userId);
        if (current == null) {
            return 0;
        }
        current.setLastLoginAt(lastLoginAt);
        return 1;
    }

    @Override
    public int logicDelete(Long userId) {
        SysUser current = selectById(userId);
        if (current == null) {
            return 0;
        }
        current.setIsDeleted(1);
        return 1;
    }

    @Override
    public List<SysUser> selectPage(UserPageQuery query) {
        List<SysUser> matched = filter(query);
        int offset = query.getOffset();
        int size = query.getSafePageSize();
        return matched.stream()
                .skip(offset)
                .limit(size)
                .collect(Collectors.toList());
    }

    @Override
    public long countPage(UserPageQuery query) {
        return filter(query).size();
    }

    @Override
    public long countActiveSuperAdmins(Long excludeUserId) {
        return activeSuperAdminIds(excludeUserId).size();
    }

    @Override
    public List<Long> selectActiveSuperAdminIdsForUpdate() {
        return new ArrayList<>(activeSuperAdminIds(null));
    }

    private List<Long> activeSuperAdminIds(Long excludeUserId) {
        return store.users.keySet().stream()
                .filter(store::isEnabledAndNotDeleted)
                .filter(store::hasSuperAdminRole)
                .filter(id -> excludeUserId == null || !id.equals(excludeUserId))
                .collect(Collectors.toList());
    }

    private List<SysUser> filter(UserPageQuery query) {
        return store.users.values().stream()
                .filter(u -> !deleted(u))
                .filter(u -> query.getUsername() == null || query.getUsername().isEmpty()
                        || u.getUsername().contains(query.getUsername()))
                .filter(u -> query.getRealName() == null || query.getRealName().isEmpty()
                        || (u.getRealName() != null && u.getRealName().contains(query.getRealName())))
                .filter(u -> query.getStatus() == null || query.getStatus().equals(u.getStatus()))
                .filter(u -> query.getRoleCode() == null || query.getRoleCode().isEmpty()
                        || hasRoleCode(u.getId(), query.getRoleCode()))
                .collect(Collectors.toList());
    }

    private boolean hasRoleCode(Long userId, String roleCode) {
        Set<Long> roleIds = store.userRoles.get(userId);
        if (roleIds == null) {
            return false;
        }
        for (Long roleId : roleIds) {
            SysRole role = store.roles.get(roleId);
            if (role != null && roleCode.equals(role.getRoleCode())) {
                return true;
            }
        }
        return false;
    }

    private static boolean deleted(SysUser user) {
        return user.getIsDeleted() != null && user.getIsDeleted() == 1;
    }
}
