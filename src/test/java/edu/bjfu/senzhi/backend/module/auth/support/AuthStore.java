package edu.bjfu.senzhi.backend.module.auth.support;

import edu.bjfu.senzhi.backend.module.auth.entity.SysRole;
import edu.bjfu.senzhi.backend.module.auth.entity.SysUser;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 测试用内存存储，供 auth 模块的 Mapper 桩共享状态。
 *
 * <p>本项目未引入 Mockito，服务层测试通过实现 Mapper 接口的桩对象完成，
 * 既能验证真实调用路径，也不会因为缺少数据库而无法运行。</p>
 */
public class AuthStore {

    public final Map<Long, SysUser> users = new LinkedHashMap<>();
    public final Map<Long, SysRole> roles = new LinkedHashMap<>();
    public final Map<Long, Set<Long>> userRoles = new LinkedHashMap<>();

    private long userSeq = 0;
    private long roleSeq = 0;

    public SysUser addUser(String username, String passwordHash, String realName) {
        SysUser user = new SysUser();
        user.setId(++userSeq);
        user.setUsername(username);
        user.setPasswordHash(passwordHash);
        user.setRealName(realName);
        user.setStatus(1);
        user.setIsDeleted(0);
        user.setCreatedAt(LocalDateTime.now());
        users.put(user.getId(), user);
        return user;
    }

    public SysUser addUser(Long id, String username, String passwordHash, String realName,
                           int status, int isDeleted) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setUsername(username);
        user.setPasswordHash(passwordHash);
        user.setRealName(realName);
        user.setStatus(status);
        user.setIsDeleted(isDeleted);
        users.put(id, user);
        userSeq = Math.max(userSeq, id);
        return user;
    }

    public SysRole addRole(Long id, String roleCode, String roleName, boolean superAdmin) {
        SysRole role = new SysRole();
        role.setId(id);
        role.setRoleCode(roleCode);
        role.setRoleName(roleName);
        role.setIsSuperAdmin(superAdmin ? 1 : 0);
        role.setDataScope(superAdmin ? "ALL" : "SELF");
        role.setStatus(1);
        roles.put(id, role);
        roleSeq = Math.max(roleSeq, id);
        return role;
    }

    public void grant(Long userId, Long roleId) {
        userRoles.computeIfAbsent(userId, key -> new LinkedHashSet<>()).add(roleId);
    }

    public void revoke(Long userId, Long roleId) {
        Set<Long> ids = userRoles.get(userId);
        if (ids != null) {
            ids.remove(roleId);
        }
    }

    public long nextUserSeq() {
        return ++userSeq;
    }

    public long nextRoleSeq() {
        return ++roleSeq;
    }

    public boolean isEnabledAndNotDeleted(Long userId) {
        SysUser user = users.get(userId);
        return user != null
                && (user.getIsDeleted() == null || user.getIsDeleted() == 0)
                && user.getStatus() != null
                && user.getStatus() == 1;
    }

    public boolean hasSuperAdminRole(Long userId) {
        Set<Long> ids = userRoles.get(userId);
        if (ids == null) {
            return false;
        }
        for (Long roleId : ids) {
            SysRole role = roles.get(roleId);
            if (role != null && role.isSuperAdminRole()) {
                return true;
            }
        }
        return false;
    }
}
