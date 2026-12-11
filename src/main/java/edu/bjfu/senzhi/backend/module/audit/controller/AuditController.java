package edu.bjfu.senzhi.backend.module.audit.controller;
import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.module.audit.dto.AuditPageQuery;
import edu.bjfu.senzhi.backend.module.audit.entity.OperationLog;
import edu.bjfu.senzhi.backend.module.audit.entity.BizHistory;
import edu.bjfu.senzhi.backend.module.audit.service.AuditQueryService;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;

/** 初版仅超管可查看全域日志；系统管理员的范围待明确后开放。 */
@RestController
@RequestMapping("/api/admin")
@RequireRoles(RoleCode.SUPER_ADMIN)
public class AuditController {
    private final AuditQueryService service;
    public AuditController(AuditQueryService service) { this.service = service; }
    @GetMapping("/logs")
    public Result<PageResult<OperationLog>> listLogs(AuditPageQuery query) {
        return Result.ok(service.listLogs(query));
    }
    @GetMapping("/logs/{id}")
    public Result<OperationLog> logDetail(@PathVariable("id") Long id) {
        return Result.ok(service.logDetail(id));
    }
    @PostMapping("/logs/batch-archive")
    @AuditLog(bizType = "AUDIT_LOG", operation = "ARCHIVE", role = "SUPER_ADMIN")
    public Result<BatchDeleteResult> archiveLogs(@Valid @RequestBody BatchDeleteRequest request) {
        return Result.ok(service.archiveLogs(request));
    }
    @GetMapping("/biz-history")
    public Result<PageResult<BizHistory>> listHistories(AuditPageQuery query) {
        return Result.ok(service.listHistories(query));
    }
    @GetMapping("/biz-history/{id}")
    public Result<BizHistory> historyDetail(@PathVariable("id") Long id) {
        return Result.ok(service.historyDetail(id));
    }
    @PostMapping("/biz-history/batch-archive")
    @AuditLog(bizType = "BIZ_HISTORY", operation = "ARCHIVE", role = "SUPER_ADMIN")
    public Result<BatchDeleteResult> archiveHistories(@Valid @RequestBody BatchDeleteRequest request) {
        return Result.ok(service.archiveHistories(request));
    }
}
