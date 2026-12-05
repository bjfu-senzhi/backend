package edu.bjfu.senzhi.backend.module.auth.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * sys_user_role 数据访问（M1 独享，禁止其他模块直接注入）。
 */
public interface SysUserRoleMapper {

    List<Long> selectRoleIdsByUserId(@Param("userId") Long userId);

    int insertBatch(@Param("userId") Long userId,
                    @Param("roleIds") Collection<Long> roleIds,
                    @Param("grantedBy") Long grantedBy);

    int deleteByUserAndRoles(@Param("userId") Long userId,
                             @Param("roleIds") Collection<Long> roleIds);

    int deleteByUserId(@Param("userId") Long userId);
}
