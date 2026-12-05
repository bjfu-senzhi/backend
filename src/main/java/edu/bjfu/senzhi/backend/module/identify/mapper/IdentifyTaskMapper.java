package edu.bjfu.senzhi.backend.module.identify.mapper;

import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyQuery;
import edu.bjfu.senzhi.backend.module.identify.entity.IdentifyTask;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 识别任务 Mapper（表 ai_identify_task）。
 */
public interface IdentifyTaskMapper {

    int insert(IdentifyTask task);

    IdentifyTask selectById(@Param("id") Long id);

    List<IdentifyTask> selectPage(@Param("q") IdentifyQuery q,
                                  @Param("userId") Long userId,
                                  @Param("admin") boolean admin);

    long countPage(@Param("q") IdentifyQuery q,
                   @Param("userId") Long userId,
                   @Param("admin") boolean admin);

    /** PENDING → PROCESSING，并记录开始时间。 */
    int markProcessing(@Param("id") Long id, @Param("startedAt") LocalDateTime startedAt);

    /** PROCESSING → SUCCESS / FAILED，记录结束时间、失败原因与模拟标识。 */
    int markFinished(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("finishedAt") LocalDateTime finishedAt,
                     @Param("errorMsg") String errorMsg,
                     @Param("mockFlag") Boolean mockFlag);

    int markDeleted(@Param("id") Long id);
}
