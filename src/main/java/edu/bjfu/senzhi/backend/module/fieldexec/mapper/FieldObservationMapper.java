package edu.bjfu.senzhi.backend.module.fieldexec.mapper;

import edu.bjfu.senzhi.backend.module.fieldexec.dto.ObservationQuery;
import edu.bjfu.senzhi.backend.module.fieldexec.entity.FieldObservation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 现场观察记录 Mapper（表 field_observation，M8 独享写入）。 */
public interface FieldObservationMapper {

    int insert(FieldObservation observation);

    int update(FieldObservation observation);

    FieldObservation selectById(@Param("id") Long id);

    List<FieldObservation> selectPage(@Param("q") ObservationQuery q,
                                      @Param("unitId") Long unitId,
                                      @Param("admin") boolean admin);

    long countPage(@Param("q") ObservationQuery q,
                   @Param("unitId") Long unitId,
                   @Param("admin") boolean admin);

    /** 某任务下已提交的观察记录数（用于验收完整性校验）。 */
    long countSubmittedByTask(@Param("taskId") Long taskId);

    int markDeleted(@Param("id") Long id);
}
