package edu.bjfu.senzhi.backend.module.auth.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.auth.dto.GrantRolesRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UpdateUserStatusRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UserPageQuery;
import edu.bjfu.senzhi.backend.module.auth.service.AdminUserService;
import edu.bjfu.senzhi.backend.module.auth.vo.AdminUserVO;
import edu.bjfu.senzhi.backend.module.auth.vo.RoleVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 后台账号管理接口（/api/admin/**），仅系统管理员与超级管理员可访问。
 *
 * <p>无权限访问由 {@code AuthInterceptor} 返回 403。</p>
 */
@RestController
@RequestMapping("/api/admin")
@RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping("/users")
    public Result<PageResult<AdminUserVO>> page(UserPageQuery query) {
        return Result.ok(adminUserService.page(query));
    }

    @GetMapping("/users/{id}")
    public Result<AdminUserVO> detail(@PathVariable("id") Long id) {
        return Result.ok(adminUserService.getDetail(id));
    }

    @PutMapping("/users/{id}/status")
    @AuditLog(bizType = "USER", operation = "UPDATE_STATUS", idArg = 0)
    public Result<Void> updateStatus(@PathVariable("id") Long id,
                                     @Valid @RequestBody UpdateUserStatusRequest request) {
        adminUserService.updateStatus(id, request);
        return Result.ok("账号状态已更新", null);
    }

    @PutMapping("/users/{id}/roles")
    @AuditLog(bizType = "USER", operation = "GRANT_ROLES", idArg = 0)
    public Result<Void> grantRoles(@PathVariable("id") Long id,
                                   @Valid @RequestBody GrantRolesRequest request) {
        adminUserService.grantRoles(id, request);
        return Result.ok("角色授权已更新", null);
    }

    @PostMapping("/users/batch-delete")
    @AuditLog(bizType = "USER", operation = "BATCH_DELETE")
    public Result<BatchDeleteResult> batchDelete(@Valid @RequestBody BatchDeleteRequest request) {
        BatchDeleteResult result = adminUserService.batchDelete(request);
        String message = result.getFailCount() == 0
                ? "批量删除完成"
                : "部分账号未能删除，请查看失败明细";
        return Result.ok(message, result);
    }

    @GetMapping("/roles")
    public Result<List<RoleVO>> listRoles() {
        return Result.ok(adminUserService.listRoles());
    }
}
