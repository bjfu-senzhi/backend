package edu.bjfu.senzhi.backend.module.taskplan.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessService;
import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskQuery;
import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskCancelRequest;
import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskReassignRequest;
import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskSaveRequest;
import edu.bjfu.senzhi.backend.module.taskplan.service.TaskPlanService;
import edu.bjfu.senzhi.backend.module.taskplan.vo.TaskPlanVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 野外任务接口。
 *
 * <p>这里的 URL 都位于 /api/field/tasks 下。
 * 发布任务、重新分派、取消任务等业务动作直接对应不同 POST 路径。</p>
 */
@RestController
@RequestMapping("/api/field/tasks")
@RequireLogin
public class TaskPlanController {
    private final TaskPlanService taskPlanService;
    private final OrgAccessService accessService;

    public TaskPlanController(TaskPlanService taskPlanService,
                              OrgAccessService accessService) {
        this.taskPlanService = taskPlanService;
        this.accessService = accessService;
    }

    @GetMapping
    public Result<PageResult<TaskPlanVO>> page(@Valid TaskQuery query) {
        return Result.ok(taskPlanService.page(query, accessService.requireCurrent()));
    }

    @GetMapping("/{id}")
    public Result<TaskPlanVO> detail(@PathVariable Long id) {
        return Result.ok(taskPlanService.detail(id, accessService.requireCurrent()));
    }

    @PostMapping
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    @AuditLog(bizType = "TASK", operation = "CREATE", resultId = true)
    public Result<Long> create(@Valid @RequestBody TaskSaveRequest request) {
        return Result.ok("任务草稿已保存",
                taskPlanService.create(request, accessService.requireCurrent()));
    }

    @PutMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    @AuditLog(bizType = "TASK", operation = "UPDATE", idArg = 0)
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody TaskSaveRequest request) {
        taskPlanService.update(id, request, accessService.requireCurrent());
        return Result.ok("任务草稿已修改", null);
    }

    /**
     * 发布任务。
     *
     * <p>HTTP：POST /api/field/tasks/{id}/publish</p>
     * <p>Controller 只负责转交，具体校验、事务和快照在 TaskPlanService 中完成。</p>
     */
    @PostMapping("/{id}/publish")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    @AuditLog(bizType = "TASK", operation = "PUBLISH", idArg = 0)
    public Result<TaskPlanVO> publish(@PathVariable Long id) {
        return Result.ok("任务发布成功，计划已锁定",
                taskPlanService.publish(id, accessService.requireCurrent()));
    }

    /**
     * 重新分派任务。
     *
     * <p>请求体中的 executorId 是新执行人员，reason 是分派或拒收原因。</p>
     */
    @PostMapping("/{id}/reassign")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    @AuditLog(bizType = "TASK", operation = "REASSIGN", idArg = 0)
    public Result<TaskPlanVO> reassign(@PathVariable Long id,
                                       @Valid @RequestBody TaskReassignRequest request) {
        return Result.ok("任务重新分派成功",
                taskPlanService.reassign(id, request, accessService.requireCurrent()));
    }

    /** 取消尚未开始执行的任务，必须填写取消原因。 */
    @PostMapping("/{id}/cancel")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    @AuditLog(bizType = "TASK", operation = "CANCEL", idArg = 0)
    public Result<TaskPlanVO> cancel(@PathVariable Long id,
                                     @Valid @RequestBody TaskCancelRequest request) {
        return Result.ok("任务已取消",
                taskPlanService.cancel(id, request.getReason(), accessService.requireCurrent()));
    }

    @DeleteMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    @AuditLog(bizType = "TASK", operation = "DELETE", idArg = 0)
    public Result<Void> delete(@PathVariable Long id) {
        taskPlanService.delete(id, accessService.requireCurrent());
        return Result.ok("任务草稿已删除", null);
    }

    @PostMapping("/batch-delete")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    @AuditLog(bizType = "TASK", operation = "BATCH_DELETE")
    public Result<BatchDeleteResult> batchDelete(
            @Valid @RequestBody BatchDeleteRequest request) {
        return Result.ok("批量删除完成",
                taskPlanService.batchDelete(
                        request.getIds(), accessService.requireCurrent()));
    }
}
