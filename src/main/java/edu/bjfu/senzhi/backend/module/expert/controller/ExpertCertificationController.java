package edu.bjfu.senzhi.backend.module.expert.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.*;
import edu.bjfu.senzhi.backend.common.security.*;
import edu.bjfu.senzhi.backend.module.expert.dto.*;
import edu.bjfu.senzhi.backend.module.expert.service.ExpertCertificationService;
import edu.bjfu.senzhi.backend.module.expert.vo.ExpertViews;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/expert")
public class ExpertCertificationController {
    private final ExpertCertificationService service;

    public ExpertCertificationController(ExpertCertificationService service) { this.service = service; }

    @PostMapping("/applications")
    @RequireLogin
    @AuditLog(bizType = "EXPERT_CERT", operation = "APPLY", resultId = true)
    public Result<Long> apply(@Valid @RequestBody ExpertRequests.Application body) {
        return Result.ok(service.apply(body));
    }

    @GetMapping("/applications/me")
    @RequireLogin
    public Result<ExpertViews.Application> current() {
        return Result.ok(service.current());
    }

    @GetMapping("/applications/me/history")
    @RequireLogin
    public Result<List<ExpertViews.Application>> history() {
        return Result.ok(service.history());
    }

    @GetMapping("/applications/{id}")
    @RequireLogin
    public Result<ExpertViews.Application> detail(@PathVariable("id") Long id) {
        return Result.ok(service.detail(id));
    }

    @GetMapping("/admin/applications")
    @RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
    public Result<PageResult<ExpertViews.Application>> adminPage(@Valid ExpertReviewQuery query) {
        return Result.ok(service.adminPage(query));
    }

    @PostMapping("/admin/applications/{id}/review")
    @RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
    @AuditLog(bizType = "EXPERT_CERT", operation = "REVIEW", idArg = 0)
    public Result<Void> review(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Review body) {
        service.review(id, body);
        return Result.ok();
    }

    @GetMapping("/specialists")
    @RequireLogin
    public Result<PageResult<ExpertViews.Specialist>> available(@Valid ExpertReviewQuery query) {
        return Result.ok(service.available(query));
    }
}
