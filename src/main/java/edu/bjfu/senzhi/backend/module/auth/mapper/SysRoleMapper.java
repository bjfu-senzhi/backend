package edu.bjfu.senzhi.backend.module.auth.mapper;

import edu.bjfu.senzhi.backend.module.auth.entity.SysRole;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * sys_role 数据访问（M1 独享，禁止其他模块直接注入）。
 */
public interface SysRoleMapper {

    List<SysRole> selectAll();

    SysRole selectByCode(@Param("roleCode") String roleCode);

    List<SysRole> selectByUserId(@Param("userId") Long userId);

    List<Long> selectRoleIdsByUserId(@Param("userId") Long userId);
}
