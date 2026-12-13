package edu.bjfu.senzhi.backend.module.expert.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.*;
import edu.bjfu.senzhi.backend.common.security.*;
import edu.bjfu.senzhi.backend.module.expert.dto.*;
import edu.bjfu.senzhi.backend.module.expert.service.VerificationService;
import edu.bjfu.senzhi.backend.module.expert.vo.ExpertViews;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/expert/verifications")
public class VerificationController {
    private final VerificationService service;

    public VerificationController(VerificationService service) { this.service = service; }

    @PostMapping
    @RequireLogin
    @AuditLog(bizType = "VERIFICATION", operation = "CREATE", resultId = true)
    public Result<Long> create(@Valid @RequestBody ExpertRequests.VerificationRequest body) {
        return Result.ok(service.create(body));
    }

    @GetMapping("/mine")
    @RequireLogin
    public Result<PageResult<ExpertViews.Review>> mine(@Valid ExpertReviewQuery query) {
        return Result.ok(service.mine(query));
    }

    @GetMapping("/admin")
    @RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
    public Result<PageResult<ExpertViews.Review>> adminPage(@Valid ExpertReviewQuery query) {
        return Result.ok(service.adminPage(query));
    }

    @GetMapping("/workbench")
    @RequireRoles(RoleCode.EXPERT)
    public Result<PageResult<ExpertViews.Review>> workbench(@Valid ExpertReviewQuery query) {
        return Result.ok(service.workbench(query));
    }

    @GetMapping("/by-identification/{id}")
    @RequireLogin
    public Result<List<ExpertViews.Review>> forIdentification(@PathVariable("id") Long id) {
        return Result.ok(service.forIdentification(id));
    }

    @GetMapping("/by-observation/{id}")
    @RequireLogin
    public Result<List<ExpertViews.Review>> forObservation(@PathVariable("id") Long id) {
        return Result.ok(service.forObservation(id));
    }

    @GetMapping("/{id}")
    @RequireLogin
    public Result<ExpertViews.Review> detail(@PathVariable("id") Long id) {
        return Result.ok(service.detail(id));
    }

    @GetMapping("/{id}/history")
    @RequireLogin
    public Result<List<ExpertViews.Round>> history(@PathVariable("id") Long id) {
        return Result.ok(service.detail(id).rounds);
    }

    @GetMapping("/{id}/source")
    @RequireLogin
    public Result<ExpertViews.Source> source(@PathVariable("id") Long id, @RequestParam(name = "taskId", required = false) Long taskId,
            @RequestParam(name = "unitId", required = false) Long unitId) {
        return Result.ok(service.originalSource(id, taskId, unitId));
    }

    @PostMapping("/{id}/assign")
    @RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
    @AuditLog(bizType = "VERIFICATION", operation = "ASSIGN", idArg = 0)
    public Result<Void> assign(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Assignment body) {
        service.assign(id, body);
        return Result.ok();
    }

    @PostMapping("/{id}/decisions")
    @RequireRoles(RoleCode.EXPERT)
    @AuditLog(bizType = "VERIFICATION", operation = "DECIDE", idArg = 0, role = "EXPERT")
    public Result<Long> submit(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Conclusion body) {
        return Result.ok(service.submit(id, body));
    }

    @PostMapping("/{id}/supplement")
    @RequireLogin
    @AuditLog(bizType = "VERIFICATION", operation = "SUPPLEMENT", idArg = 0)
    public Result<Void> supplement(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Text body) {
        service.supplement(id, body);
        return Result.ok();
    }
}
