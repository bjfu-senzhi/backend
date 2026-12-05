package edu.bjfu.senzhi.backend.module.file.mapper;

import edu.bjfu.senzhi.backend.module.file.entity.SysFile;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * sys_file 数据访问（M1 独享，禁止其他模块直接注入）。
 */
public interface SysFileMapper {

    SysFile selectById(@Param("id") Long id);

    int insert(SysFile file);

    int logicDelete(@Param("id") Long id);

    List<SysFile> selectByBiz(@Param("bizType") String bizType, @Param("bizId") Long bizId);
}
