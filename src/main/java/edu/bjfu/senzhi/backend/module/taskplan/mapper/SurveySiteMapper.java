package edu.bjfu.senzhi.backend.module.taskplan.mapper;

import edu.bjfu.senzhi.backend.module.taskplan.entity.SurveySite;
import edu.bjfu.senzhi.backend.module.taskplan.vo.SurveySiteVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 任务计划点 Mapper（M7 独享写入 field_survey_site）。 */
public interface SurveySiteMapper {
    SurveySite selectById(@Param("id") Long id);
    List<SurveySite> selectByTask(@Param("taskId") Long taskId);
    List<SurveySiteVO> selectVOsByTask(@Param("taskId") Long taskId);
    int insert(SurveySite site);
    int markDeletedByTask(@Param("taskId") Long taskId);
    long countByTask(@Param("taskId") Long taskId);
    long countRequiredByTask(@Param("taskId") Long taskId);
}
