package edu.bjfu.senzhi.backend.module.auth.support;

import edu.bjfu.senzhi.backend.module.auth.entity.SysRole;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysRoleMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * {@link SysRoleMapper} 的内存实现，仅用于单元测试。
 */
public class InMemorySysRoleMapper implements SysRoleMapper {

    private final AuthStore store;

    public InMemorySysRoleMapper(AuthStore store) {
        this.store = store;
    }

    @Override
    public List<SysRole> selectAll() {
        return store.roles.values().stream()
                .filter(role -> role.getStatus() == null || role.getStatus() == 1)
                .collect(Collectors.toList());
    }

    @Override
    public SysRole selectByCode(String roleCode) {
        return store.roles.values().stream()
                .filter(role -> roleCode != null && roleCode.equals(role.getRoleCode()))
                .findFirst().orElse(null);
    }

    @Override
    public List<SysRole> selectByUserId(Long userId) {
        Set<Long> ids = store.userRoles.get(userId);
        if (ids == null) {
            return new ArrayList<>();
        }
        return ids.stream()
                .map(store.roles::get)
                .filter(role -> role != null)
                .collect(Collectors.toList());
    }

    @Override
    public List<Long> selectRoleIdsByUserId(Long userId) {
        Set<Long> ids = store.userRoles.get(userId);
        return ids == null ? new ArrayList<>() : new ArrayList<>(ids);
    }
}
