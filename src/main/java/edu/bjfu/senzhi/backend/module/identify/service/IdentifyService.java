package edu.bjfu.senzhi.backend.module.identify.service;

import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyCreateRequest;
import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyQuery;
import edu.bjfu.senzhi.backend.module.identify.vo.IdentifyTaskVO;

/**
 * 识别任务服务（识图 + 知音共用一套状态机）。
 */
public interface IdentifyService {

    /**
     * 创建识别任务并触发执行。
     *
     * @return 新任务 ID
     */
    Long create(IdentifyCreateRequest request, Long userId);

    /** 任务详情（含候选结果），非本人且非管理员抛 403。 */
    IdentifyTaskVO getDetail(Long taskId, Long userId, boolean admin);

    /** 识别历史分页。 */
    PageResult<IdentifyTaskVO> page(IdentifyQuery query, Long userId, boolean admin);

    /** 失败任务重试：新建一条任务并以 retry_of_task_id 关联原任务，原结果不覆盖。 */
    IdentifyTaskVO retry(Long taskId, Long userId, boolean admin);
}
