package edu.bjfu.senzhi.backend.module.auth.support;

import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserRoleMapper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * {@link SysUserRoleMapper} 的内存实现，仅用于单元测试。
 */
public class InMemorySysUserRoleMapper implements SysUserRoleMapper {

    private final AuthStore store;

    public InMemorySysUserRoleMapper(AuthStore store) {
        this.store = store;
    }

    @Override
    public List<Long> selectRoleIdsByUserId(Long userId) {
        Set<Long> ids = store.userRoles.get(userId);
        return ids == null ? new ArrayList<>() : new ArrayList<>(ids);
    }

    @Override
    public int insertBatch(Long userId, Collection<Long> roleIds, Long grantedBy) {
        if (roleIds == null || roleIds.isEmpty()) {
            return 0;
        }
        Set<Long> ids = store.userRoles.computeIfAbsent(userId, key -> new LinkedHashSet<>());
        int before = ids.size();
        ids.addAll(roleIds);
        return ids.size() - before;
    }

    @Override
    public int deleteByUserAndRoles(Long userId, Collection<Long> roleIds) {
        Set<Long> ids = store.userRoles.get(userId);
        if (ids == null || roleIds == null || roleIds.isEmpty()) {
            return 0;
        }
        int before = ids.size();
        ids.removeAll(roleIds);
        return before - ids.size();
    }

    @Override
    public int deleteByUserId(Long userId) {
        Set<Long> ids = store.userRoles.remove(userId);
        return ids == null ? 0 : ids.size();
    }
}
