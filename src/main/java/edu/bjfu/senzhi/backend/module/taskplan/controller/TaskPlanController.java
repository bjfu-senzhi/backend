package edu.bjfu.senzhi.backend.module.taskplan.controller;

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

/** 野外任务计划、计划点与发布接口（M7）。 */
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
    public Result<Long> create(@Valid @RequestBody TaskSaveRequest request) {
        return Result.ok("任务草稿已保存",
                taskPlanService.create(request, accessService.requireCurrent()));
    }

    @PutMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody TaskSaveRequest request) {
        taskPlanService.update(id, request, accessService.requireCurrent());
        return Result.ok("任务草稿已修改", null);
    }

    @PostMapping("/{id}/publish")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<TaskPlanVO> publish(@PathVariable Long id) {
        return Result.ok("任务发布成功，计划已锁定",
                taskPlanService.publish(id, accessService.requireCurrent()));
    }

    @PostMapping("/{id}/reassign")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<TaskPlanVO> reassign(@PathVariable Long id,
                                       @Valid @RequestBody TaskReassignRequest request) {
        return Result.ok("任务重新分派成功",
                taskPlanService.reassign(id, request, accessService.requireCurrent()));
    }

    @PostMapping("/{id}/cancel")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<TaskPlanVO> cancel(@PathVariable Long id,
                                     @Valid @RequestBody TaskCancelRequest request) {
        return Result.ok("任务已取消",
                taskPlanService.cancel(id, request.getReason(), accessService.requireCurrent()));
    }

    @DeleteMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<Void> delete(@PathVariable Long id) {
        taskPlanService.delete(id, accessService.requireCurrent());
        return Result.ok("任务草稿已删除", null);
    }

    @PostMapping("/batch-delete")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<BatchDeleteResult> batchDelete(
            @Valid @RequestBody BatchDeleteRequest request) {
        return Result.ok("批量删除完成",
                taskPlanService.batchDelete(
                        request.getIds(), accessService.requireCurrent()));
    }
}
