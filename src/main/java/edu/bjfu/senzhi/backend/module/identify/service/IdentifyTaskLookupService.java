package edu.bjfu.senzhi.backend.module.identify.service;

import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyTaskSnapshot;

/**
 * 识别任务的只读查询能力，供其他模块（如 sample 转存样本）校验任务归属与状态。
 *
 * <p>刻意只暴露精简快照：跨模块不需要、也不应该看到候选结果与文件明细。</p>
 */
public interface IdentifyTaskLookupService {

    /** 按 ID 查询任务快照，不存在或已逻辑删除返回 {@code null}。 */
    IdentifyTaskSnapshot find(Long taskId);
}
