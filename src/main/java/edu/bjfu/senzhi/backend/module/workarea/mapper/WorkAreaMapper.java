package edu.bjfu.senzhi.backend.module.workarea.mapper;

import edu.bjfu.senzhi.backend.module.workarea.dto.WorkAreaQuery;
import edu.bjfu.senzhi.backend.module.workarea.entity.WorkArea;
import edu.bjfu.senzhi.backend.module.workarea.vo.WorkAreaVO;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/** 作业区 Mapper（M7 独享写入 field_work_area）。 */
public interface WorkAreaMapper {
    List<WorkAreaVO> selectPage(@Param("q") WorkAreaQuery q,
                                @Param("orgIds") Collection<Long> orgIds,
                                @Param("global") boolean global);

    long countPage(@Param("q") WorkAreaQuery q,
                   @Param("orgIds") Collection<Long> orgIds,
                   @Param("global") boolean global);

    WorkAreaVO selectDetail(@Param("id") Long id);

    WorkArea selectById(@Param("id") Long id);

    List<WorkAreaVO> selectChildren(@Param("parentId") Long parentId);

    List<WorkArea> selectSiblings(@Param("projectId") Long projectId,
                                  @Param("parentId") Long parentId,
                                  @Param("excludeId") Long excludeId);

    int insert(WorkArea area);

    int update(WorkArea area);

    int markDeleted(@Param("id") Long id);

    long countRelatedChildren(@Param("id") Long id);

    long countRelatedTasks(@Param("id") Long id);
}
