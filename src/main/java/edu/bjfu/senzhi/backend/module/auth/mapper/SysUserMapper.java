package edu.bjfu.senzhi.backend.module.auth.mapper;

import edu.bjfu.senzhi.backend.module.auth.dto.UserPageQuery;
import edu.bjfu.senzhi.backend.module.auth.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * sys_user 数据访问（M1 独享，禁止其他模块直接注入）。
 */
public interface SysUserMapper {

    SysUser selectById(@Param("id") Long id);

    SysUser selectByUsername(@Param("username") String username);

    SysUser selectByEmail(@Param("email") String email);

    int insert(SysUser user);

    int updateProfile(SysUser user);

    int updatePassword(@Param("userId") Long userId, @Param("passwordHash") String passwordHash);

    int updateStatus(@Param("userId") Long userId, @Param("status") Integer status);

    int touchLastLoginAt(@Param("userId") Long userId, @Param("lastLoginAt") LocalDateTime lastLoginAt);

    int logicDelete(@Param("userId") Long userId);

    List<SysUser> selectPage(@Param("q") UserPageQuery query);

    long countPage(@Param("q") UserPageQuery query);

    /**
     * 统计“有效超管”：未删除、已启用且拥有 SUPER_ADMIN 角色。
     *
     * @param excludeUserId 需要从统计中排除的用户（通常为待操作用户），可为 null
     */
    long countActiveSuperAdmins(@Param("excludeUserId") Long excludeUserId);

    /**
     * 以排他锁读取全部有效超管 ID，用于事务内串行化“最后超管”判定。
     */
    List<Long> selectActiveSuperAdminIdsForUpdate();
}
