package edu.bjfu.senzhi.backend.module.fieldexec.mapper;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.module.fieldexec.entity.GpsCheckLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** GPS 核验日志 Mapper（表 field_gps_check_log，M8 独享写入）。 */
public interface GpsCheckLogMapper {

    int insert(GpsCheckLog log);

    GpsCheckLog selectById(@Param("id") Long id);

    /** 分页列表；admin 可见全部，否则按单位隔离。 */
    List<GpsCheckLog> selectPage(@Param("q") PageQuery q,
                                 @Param("taskId") Long taskId,
                                 @Param("checkResult") String checkResult,
                                 @Param("executorId") Long executorId,
                                 @Param("unitId") Long unitId,
                                 @Param("admin") boolean admin);

    long countPage(@Param("taskId") Long taskId,
                   @Param("checkResult") String checkResult,
                   @Param("executorId") Long executorId,
                   @Param("unitId") Long unitId,
                   @Param("admin") boolean admin);

    /** 统计某任务下 GPS 实测到达的点位数（用于验收完整性校验）。 */
    long countArrivedByTask(@Param("taskId") Long taskId);
}
