package edu.bjfu.senzhi.backend.module.org.controller;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.org.dto.ProjectQuery;
import edu.bjfu.senzhi.backend.module.org.dto.ProjectSaveRequest;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessService;
import edu.bjfu.senzhi.backend.module.org.service.OrgService;
import edu.bjfu.senzhi.backend.module.org.vo.ProjectVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** 调查项目接口（M7）。 */
@RestController
@RequestMapping("/api/field/projects")
@RequireLogin
public class ProjectController {
    private final OrgService orgService;
    private final OrgAccessService accessService;

    public ProjectController(OrgService orgService, OrgAccessService accessService) {
        this.orgService = orgService;
        this.accessService = accessService;
    }

    @GetMapping
    public Result<PageResult<ProjectVO>> page(@Valid ProjectQuery query) {
        return Result.ok(orgService.pageProjects(query, accessService.requireCurrent()));
    }

    @GetMapping("/{id}")
    public Result<ProjectVO> detail(@PathVariable Long id) {
        return Result.ok(orgService.projectDetail(id, accessService.requireCurrent()));
    }

    @PostMapping
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<Long> create(@Valid @RequestBody ProjectSaveRequest request) {
        return Result.ok("项目创建成功",
                orgService.createProject(request, accessService.requireCurrent()));
    }

    @PutMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody ProjectSaveRequest request) {
        orgService.updateProject(id, request, accessService.requireCurrent());
        return Result.ok("项目修改成功", null);
    }

    @DeleteMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<Void> delete(@PathVariable Long id) {
        orgService.deleteProject(id, accessService.requireCurrent());
        return Result.ok("项目已归档删除", null);
    }

    @PostMapping("/batch-delete")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<BatchDeleteResult> batchDelete(
            @Valid @RequestBody BatchDeleteRequest request) {
        return Result.ok("批量删除完成",
                orgService.batchDeleteProjects(
                        request.getIds(), accessService.requireCurrent()));
    }
}
