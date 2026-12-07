package edu.bjfu.senzhi.backend.module.sample.service;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.sample.dto.SampleCreateRequest;
import edu.bjfu.senzhi.backend.module.sample.dto.SampleQuery;
import edu.bjfu.senzhi.backend.module.sample.vo.SampleStatsVO;
import edu.bjfu.senzhi.backend.module.sample.vo.SampleVO;

import java.util.List;

/**
 * 样本中心服务：样本生命周期、待鉴定队列与统计。
 */
public interface SampleService {

    /**
     * 保存样本（幂等）：同一 file_id 已存在样本时直接返回既有样本 ID。
     */
    Long save(SampleCreateRequest request, Long userId);

    PageResult<SampleVO> page(SampleQuery query, Long userId, boolean admin);

    SampleVO detail(Long id, Long userId, boolean admin);

    void delete(Long id, Long userId, boolean admin);

    BatchDeleteResult batchDelete(BatchDeleteRequest request, Long userId, boolean admin);

    /**
     * 样本统计。传入 speciesIds 时按给定顺序为每个物种补齐 0 值行（植物无音频返回 0）。
     */
    SampleStatsVO stats(List<Long> speciesIds, Long userId, boolean admin);
}
