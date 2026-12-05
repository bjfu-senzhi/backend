package edu.bjfu.senzhi.backend.module.org.mapper;

import edu.bjfu.senzhi.backend.module.org.dto.ProjectQuery;
import edu.bjfu.senzhi.backend.module.org.entity.FieldProject;
import edu.bjfu.senzhi.backend.module.org.vo.ProjectVO;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/** 调查项目 Mapper（M7 独享写入 field_project）。 */
public interface ProjectMapper {
    List<ProjectVO> selectPage(@Param("q") ProjectQuery q,
                               @Param("orgIds") Collection<Long> orgIds,
                               @Param("global") boolean global);

    long countPage(@Param("q") ProjectQuery q,
                   @Param("orgIds") Collection<Long> orgIds,
                   @Param("global") boolean global);

    ProjectVO selectDetail(@Param("id") Long id);

    FieldProject selectById(@Param("id") Long id);

    int insert(FieldProject project);

    int update(FieldProject project);

    int markDeleted(@Param("id") Long id);

    long countRelatedAreas(@Param("projectId") Long projectId);

    long countRelatedTasks(@Param("projectId") Long projectId);
}
