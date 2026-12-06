package edu.bjfu.senzhi.backend.module.taskplan.service;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessScope;
import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskQuery;
import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskReassignRequest;
import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskSaveRequest;
import edu.bjfu.senzhi.backend.module.taskplan.vo.TaskPlanVO;

import java.util.List;

public interface TaskPlanService {
    PageResult<TaskPlanVO> page(TaskQuery query, OrgAccessScope scope);
    TaskPlanVO detail(Long id, OrgAccessScope scope);
    Long create(TaskSaveRequest request, OrgAccessScope scope);
    void update(Long id, TaskSaveRequest request, OrgAccessScope scope);
    TaskPlanVO publish(Long id, OrgAccessScope scope);
    TaskPlanVO reassign(Long id, TaskReassignRequest request, OrgAccessScope scope);
    TaskPlanVO cancel(Long id, String reason, OrgAccessScope scope);
    void delete(Long id, OrgAccessScope scope);
    BatchDeleteResult batchDelete(List<Long> ids, OrgAccessScope scope);
}
