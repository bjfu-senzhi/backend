package edu.bjfu.senzhi.backend.module.file.mapper;

import edu.bjfu.senzhi.backend.module.file.entity.SysFileRelation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * sys_file_relation 数据访问（M1 独享，禁止其他模块直接注入）。
 */
public interface SysFileRelationMapper {

    SysFileRelation selectByBizAndFile(@Param("bizType") String bizType,
                                       @Param("bizId") Long bizId,
                                       @Param("fileId") Long fileId);

    int insert(SysFileRelation relation);

    int updateSortOrder(@Param("id") Long id, @Param("sortOrder") Integer sortOrder);

    List<SysFileRelation> selectByFileId(@Param("fileId") Long fileId);
}
