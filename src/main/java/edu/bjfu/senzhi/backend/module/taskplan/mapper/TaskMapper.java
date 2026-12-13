package edu.bjfu.senzhi.backend.module.taskplan.mapper;

import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskQuery;
import edu.bjfu.senzhi.backend.module.taskplan.entity.FieldTask;
import edu.bjfu.senzhi.backend.module.taskplan.vo.TaskExecutionSnapshot;
import edu.bjfu.senzhi.backend.module.taskplan.vo.TaskPlanVO;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/** 任务 Mapper（M7 独享写入 field_task）。 */
public interface TaskMapper {
    List<TaskPlanVO> selectPage(@Param("q") TaskQuery q,
                                @Param("orgIds") Collection<Long> orgIds,
                                @Param("global") boolean global,
                                @Param("assignedUserId") Long assignedUserId);

    long countPage(@Param("q") TaskQuery q,
                   @Param("orgIds") Collection<Long> orgIds,
                   @Param("global") boolean global,
                   @Param("assignedUserId") Long assignedUserId);

    TaskPlanVO selectDetail(@Param("id") Long id);

    FieldTask selectById(@Param("id") Long id);

    FieldTask selectByIdForUpdate(@Param("id") Long id);

    FieldTask selectByTaskNo(@Param("orgId") Long orgId,
                             @Param("taskNo") String taskNo);

    TaskExecutionSnapshot selectExecutionSnapshot(@Param("id") Long id);

    int insert(FieldTask task);

    int update(FieldTask task);

    int publish(@Param("id") Long id,
                @Param("version") String version,
                @Param("planJson") String planJson,
                @Param("publisherId") Long publisherId);

    int reassign(@Param("id") Long id,
                 @Param("executorId") Long executorId);

    int cancel(@Param("id") Long id, @Param("reason") String reason);

    int markDeleted(@Param("id") Long id);

    long countRelatedSites(@Param("id") Long id);
}
