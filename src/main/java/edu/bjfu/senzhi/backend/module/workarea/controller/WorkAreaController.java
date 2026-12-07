package edu.bjfu.senzhi.backend.module.workarea.controller;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessService;
import edu.bjfu.senzhi.backend.module.workarea.dto.WorkAreaQuery;
import edu.bjfu.senzhi.backend.module.workarea.dto.WorkAreaSaveRequest;
import edu.bjfu.senzhi.backend.module.workarea.service.WorkAreaService;
import edu.bjfu.senzhi.backend.module.workarea.vo.WorkAreaVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** 作业区及二级分区接口（M7）。 */
@RestController
@RequestMapping("/api/field/areas")
@RequireLogin
public class WorkAreaController {
    private final WorkAreaService workAreaService;
    private final OrgAccessService accessService;

    public WorkAreaController(WorkAreaService workAreaService,
                              OrgAccessService accessService) {
        this.workAreaService = workAreaService;
        this.accessService = accessService;
    }

    @GetMapping
    public Result<PageResult<WorkAreaVO>> page(@Valid WorkAreaQuery query) {
        return Result.ok(workAreaService.page(query, accessService.requireCurrent()));
    }

    @GetMapping("/{id}")
    public Result<WorkAreaVO> detail(@PathVariable Long id) {
        return Result.ok(workAreaService.detail(id, accessService.requireCurrent()));
    }

    @PostMapping
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<Long> create(@Valid @RequestBody WorkAreaSaveRequest request) {
        return Result.ok("作业区创建成功",
                workAreaService.create(request, accessService.requireCurrent()));
    }

    @PutMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody WorkAreaSaveRequest request) {
        workAreaService.update(id, request, accessService.requireCurrent());
        return Result.ok("作业区修改成功，边界版本已递增", null);
    }

    @DeleteMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<Void> delete(@PathVariable Long id) {
        workAreaService.delete(id, accessService.requireCurrent());
        return Result.ok("作业区已删除", null);
    }

    @PostMapping("/batch-delete")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<BatchDeleteResult> batchDelete(
            @Valid @RequestBody BatchDeleteRequest request) {
        return Result.ok("批量删除完成",
                workAreaService.batchDelete(
                        request.getIds(), accessService.requireCurrent()));
    }
}
