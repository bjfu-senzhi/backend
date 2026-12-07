package edu.bjfu.senzhi.backend.module.fieldexec.mapper;

import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceQuery;
import edu.bjfu.senzhi.backend.module.fieldexec.entity.TaskAcceptance;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import edu.bjfu.senzhi.backend.module.export.dto.FieldScope;

/** 成果验收 Mapper（表 field_task_acceptance，M8 独享写入）。 */
public interface TaskAcceptanceMapper {

    Long lockTask(@Param("taskId") Long taskId);

    int resolveException(@Param("taskId") long taskId, @Param("id") long id, @Param("decision") String decision);

    int recordExceptionDecision(@Param("id") long id, @Param("reviewer") long reviewer,
                                @Param("decision") String decision, @Param("reason") String reason);

    int insert(TaskAcceptance acceptance);

    int update(TaskAcceptance acceptance);

    TaskAcceptance selectById(@Param("id") Long id);

    /** 某任务最新的验收记录。 */
    TaskAcceptance selectLatestByTask(@Param("taskId") Long taskId);

    List<TaskAcceptance> selectPage(@Param("q") AcceptanceQuery q,
                                    @Param("s") FieldScope scope);

    long countPage(@Param("q") AcceptanceQuery q,
                   @Param("s") FieldScope scope);
}
