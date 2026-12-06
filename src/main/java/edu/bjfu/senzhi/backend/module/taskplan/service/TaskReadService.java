package edu.bjfu.senzhi.backend.module.taskplan.service;

import edu.bjfu.senzhi.backend.module.taskplan.vo.TaskExecutionSnapshot;

/** M8 读取已发布任务快照的公共接口；禁止直接注入 M7 Mapper。 */
public interface TaskReadService {
    TaskExecutionSnapshot getPublishedTask(Long taskId);
}
