package edu.bjfu.senzhi.backend.module.fieldexec.mapper;

import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceQuery;
import edu.bjfu.senzhi.backend.module.fieldexec.entity.TaskAcceptance;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 成果验收 Mapper（表 field_task_acceptance，M8 独享写入）。 */
public interface TaskAcceptanceMapper {

    int insert(TaskAcceptance acceptance);

    int update(TaskAcceptance acceptance);

    TaskAcceptance selectById(@Param("id") Long id);

    /** 某任务最新的验收记录。 */
    TaskAcceptance selectLatestByTask(@Param("taskId") Long taskId);

    List<TaskAcceptance> selectPage(@Param("q") AcceptanceQuery q,
                                    @Param("unitId") Long unitId,
                                    @Param("admin") boolean admin);

    long countPage(@Param("q") AcceptanceQuery q,
                   @Param("unitId") Long unitId,
                   @Param("admin") boolean admin);
}
