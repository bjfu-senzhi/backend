package edu.bjfu.senzhi.backend.module.identify.mapper;

import edu.bjfu.senzhi.backend.module.identify.entity.IdentifyResult;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 识别候选结果 Mapper（表 ai_identify_result）。
 */
public interface IdentifyResultMapper {

    int batchInsert(@Param("list") List<IdentifyResult> list);

    List<IdentifyResult> selectByTaskId(@Param("taskId") Long taskId);

    List<IdentifyResult> selectByTaskIds(@Param("taskIds") List<Long> taskIds);

    int markDeletedByTaskId(@Param("taskId") Long taskId);
}
