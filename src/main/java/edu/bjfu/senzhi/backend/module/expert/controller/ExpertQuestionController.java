package edu.bjfu.senzhi.backend.module.expert.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.*;
import edu.bjfu.senzhi.backend.common.security.*;
import edu.bjfu.senzhi.backend.module.expert.dto.*;
import edu.bjfu.senzhi.backend.module.expert.service.ExpertQuestionService;
import edu.bjfu.senzhi.backend.module.expert.service.ExpertQuestionService.TurnAction;
import edu.bjfu.senzhi.backend.module.expert.vo.ExpertViews;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/expert/questions")
public class ExpertQuestionController {
    private final ExpertQuestionService service;

    public ExpertQuestionController(ExpertQuestionService service) { this.service = service; }

    @PostMapping
    @RequireLogin
    @AuditLog(bizType = "EXPERT_QUESTION", operation = "CREATE", resultId = true)
    public Result<Long> create(@Valid @RequestBody ExpertRequests.Question body) {
        return Result.ok(service.create(body));
    }

    @PostMapping("/ai-transfer")
    @RequireLogin
    public Result<Long> transfer(@Valid @RequestBody ExpertRequests.Transfer body) {
        return Result.ok(service.createFromQa(AuthContext.getCurrentUserId(), body.sessionId, body.messageId, body.background));
    }

    @GetMapping("/mine")
    @RequireLogin
    public Result<PageResult<ExpertViews.Question>> mine(@Valid ExpertQuestionQuery query) {
        return Result.ok(service.mine(query));
    }

    @GetMapping("/public")
    public Result<PageResult<PublicExpertQuestionRow>> published(@Valid ExpertQuestionQuery query) {
        return Result.ok(service.published(query));
    }

    @GetMapping("/public/{id}")
    public Result<PublicExpertQuestionRow> publishedDetail(@PathVariable("id") Long id) {
        return Result.ok(service.publishedDetail(id));
    }

    @GetMapping("/admin")
    @RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
    public Result<PageResult<ExpertViews.Question>> adminPage(@Valid ExpertQuestionQuery query) {
        return Result.ok(service.adminPage(query));
    }

    @GetMapping("/workbench")
    @RequireRoles(RoleCode.EXPERT)
    public Result<PageResult<ExpertWorkbenchRow>> workbench(@Valid ExpertQuestionQuery query) {
        return Result.ok(service.workbench(query));
    }

    @GetMapping("/workbench/history")
    @RequireRoles(RoleCode.EXPERT)
    public Result<PageResult<ExpertViews.Question>> history(@Valid ExpertQuestionQuery query) {
        return Result.ok(service.history(query));
    }

    @GetMapping("/{id}")
    @RequireLogin
    public Result<ExpertViews.Question> detail(@PathVariable("id") Long id) {
        return Result.ok(service.detail(id));
    }

    @PostMapping("/{id}/assign")
    @RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
    @AuditLog(bizType = "EXPERT_QUESTION", operation = "ASSIGN", idArg = 0)
    public Result<Void> assign(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Assignment body) {
        service.assign(id, body);
        return Result.ok();
    }

    @PostMapping("/{id}/accept")
    @RequireRoles(RoleCode.EXPERT)
    public Result<Void> accept(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Version body) {
        service.respond(id, body.version, true, null);
        return Result.ok();
    }

    @PostMapping("/{id}/decline")
    @RequireRoles(RoleCode.EXPERT)
    public Result<Void> decline(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Decline body) {
        service.respond(id, body.version, false, body.reason);
        return Result.ok();
    }

    @PostMapping("/{id}/request-supplement")
    @RequireRoles(RoleCode.EXPERT)
    public Result<Long> requestSupplement(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Text body) {
        return Result.ok(service.turn(id, body, TurnAction.REQUEST));
    }

    @PostMapping("/{id}/supplement")
    @RequireLogin
    public Result<Long> supplement(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Text body) {
        return Result.ok(service.turn(id, body, TurnAction.SUPPLEMENT));
    }

    @PostMapping("/{id}/answer")
    @RequireRoles(RoleCode.EXPERT)
    @AuditLog(bizType = "EXPERT_QUESTION", operation = "ANSWER", idArg = 0)
    public Result<Long> answer(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Text body) {
        return Result.ok(service.turn(id, body, TurnAction.ANSWER));
    }

    @PostMapping("/{id}/comments")
    @RequireLogin
    public Result<Long> comment(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Text body) {
        return Result.ok(service.turn(id, body, TurnAction.COMMENT));
    }

    @PostMapping("/{id}/close")
    @RequireLogin
    public Result<Void> close(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Version body) {
        service.close(id, body.version);
        return Result.ok();
    }

    @PutMapping("/{id}/publication")
    @RequireLogin
    @AuditLog(bizType = "EXPERT_QUESTION", operation = "PUBLISH", idArg = 0)
    public Result<Void> publish(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Publication body) {
        service.publish(id, body);
        return Result.ok();
    }

    @PostMapping("/{id}/archive")
    @RequireLogin
    @AuditLog(bizType = "EXPERT_QUESTION", operation = "ARCHIVE", idArg = 0)
    public Result<Void> archive(@PathVariable("id") Long id, @Valid @RequestBody ExpertRequests.Version body) {
        service.archive(id, body.version);
        return Result.ok();
    }

    @PostMapping("/batch-archive")
    @RequireLogin
    @AuditLog(bizType = "EXPERT_QUESTION", operation = "BATCH_ARCHIVE")
    public Result<BatchDeleteResult> archiveBatch(@Valid @RequestBody ExpertRequests.ArchiveBatch body) {
        return Result.ok(service.archiveBatch(body));
    }
}
