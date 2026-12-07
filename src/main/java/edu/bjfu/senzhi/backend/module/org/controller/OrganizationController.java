package edu.bjfu.senzhi.backend.module.org.controller;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.org.dto.MemberQuery;
import edu.bjfu.senzhi.backend.module.org.dto.MemberSaveRequest;
import edu.bjfu.senzhi.backend.module.org.dto.OrgQuery;
import edu.bjfu.senzhi.backend.module.org.dto.OrgSaveRequest;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessService;
import edu.bjfu.senzhi.backend.module.org.service.OrgService;
import edu.bjfu.senzhi.backend.module.org.vo.OrgMemberVO;
import edu.bjfu.senzhi.backend.module.org.vo.OrganizationVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** 单位与单位成员接口（M7）。 */
@RestController
@RequestMapping("/api/field/orgs")
@RequireLogin
public class OrganizationController {
    private final OrgService orgService;
    private final OrgAccessService accessService;

    public OrganizationController(OrgService orgService, OrgAccessService accessService) {
        this.orgService = orgService;
        this.accessService = accessService;
    }

    @GetMapping
    public Result<PageResult<OrganizationVO>> page(@Valid OrgQuery query) {
        return Result.ok(orgService.pageOrganizations(query, accessService.requireCurrent()));
    }

    @GetMapping("/{id}")
    public Result<OrganizationVO> detail(@PathVariable Long id) {
        return Result.ok(orgService.organizationDetail(id, accessService.requireCurrent()));
    }

    @PostMapping
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN})
    public Result<Long> create(@Valid @RequestBody OrgSaveRequest request) {
        return Result.ok("单位创建成功", orgService.createOrganization(request));
    }

    @PutMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN})
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody OrgSaveRequest request) {
        orgService.updateOrganization(id, request);
        return Result.ok("单位修改成功", null);
    }

    @DeleteMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN})
    public Result<Void> delete(@PathVariable Long id) {
        orgService.deleteOrganization(id, accessService.requireCurrent());
        return Result.ok("单位已停用", null);
    }

    @PostMapping("/batch-delete")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN})
    public Result<BatchDeleteResult> batchDelete(
            @Valid @RequestBody BatchDeleteRequest request) {
        return Result.ok("批量停用完成",
                orgService.batchDeleteOrganizations(
                        request.getIds(), accessService.requireCurrent()));
    }

    @GetMapping("/{id}/members")
    public Result<PageResult<OrgMemberVO>> members(@PathVariable Long id,
                                                    @Valid MemberQuery query) {
        return Result.ok(orgService.pageMembers(
                id, query, accessService.requireCurrent()));
    }

    @PostMapping("/{id}/members")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<Long> addMember(@PathVariable Long id,
                                  @Valid @RequestBody MemberSaveRequest request) {
        return Result.ok("成员添加成功",
                orgService.addMember(id, request, accessService.requireCurrent()));
    }

    @PutMapping("/{id}/members/{memberId}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.ORG_ADMIN})
    public Result<Void> updateMember(@PathVariable Long id,
                                     @PathVariable Long memberId,
                                     @Valid @RequestBody MemberSaveRequest request) {
        orgService.updateMember(id, memberId, request, accessService.requireCurrent());
        return Result.ok("成员修改成功", null);
    }
}
