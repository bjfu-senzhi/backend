package edu.bjfu.senzhi.backend.module.species.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.species.dto.RevisionApplyRequest;
import edu.bjfu.senzhi.backend.module.species.dto.RevisionReviewRequest;
import edu.bjfu.senzhi.backend.module.species.entity.SpeciesRevision;
import edu.bjfu.senzhi.backend.module.species.service.SpeciesRevisionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 物种资料修订接口（M2）：登录用户提交，管理员审核。
 */
@RestController
@RequestMapping("/api/species/revisions")
public class SpeciesRevisionController {

    private final SpeciesRevisionService revisionService;

    public SpeciesRevisionController(SpeciesRevisionService revisionService) {
        this.revisionService = revisionService;
    }

    @PostMapping
    @RequireLogin
    @AuditLog(bizType = "SPECIES_REVISION", operation = "APPLY")
    public Result<Void> apply(@Valid @RequestBody RevisionApplyRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        revisionService.apply(request, user.getUserId());
        return Result.ok("修订申请已提交，等待管理员审核", null);
    }

    @GetMapping
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN})
    public Result<PageResult<SpeciesRevision>> page(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return Result.ok(revisionService.page(status, page, pageSize));
    }

    @PostMapping("/{id}/review")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN})
    @AuditLog(bizType = "SPECIES_REVISION", operation = "REVIEW", idArg = 0)
    public Result<Void> review(@PathVariable("id") Long id,
                               @Valid @RequestBody RevisionReviewRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        revisionService.review(id, request, user.getUserId());
        return Result.ok(Boolean.TRUE.equals(request.getApprove()) ? "已通过并回写档案" : "已驳回", null);
    }
}
