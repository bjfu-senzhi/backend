package edu.bjfu.senzhi.backend.module.audit.controller;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.module.audit.dto.ApiConfigRequest;
import edu.bjfu.senzhi.backend.module.audit.service.ApiConfigService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/api-configs")
@RequireRoles(RoleCode.SUPER_ADMIN)
public class ApiConfigController {
    private final ApiConfigService service;

    public ApiConfigController(ApiConfigService service) {
        this.service = service;
    }

    @GetMapping
    public Result<PageResult<Map<String, Object>>> list(
            @RequestParam(value = "apiType", required = false) String apiType,
            @RequestParam(value = "enabled", required = false) Integer enabled,
            PageQuery query) {
        return Result.ok(service.list(apiType, enabled, query));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable("id") Long id) {
        return Result.ok(service.detail(id));
    }

    @PostMapping
    @AuditLog(bizType = "API_CONFIG", operation = "CREATE", role = "SUPER_ADMIN", resultId = true)
    public Result<Map<String, Object>> create(@RequestBody ApiConfigRequest request) {
        return Result.ok(service.create(request));
    }

    @PutMapping("/{id}")
    @AuditLog(bizType = "API_CONFIG", operation = "UPDATE", role = "SUPER_ADMIN", idArg = 0)
    public Result<Map<String, Object>> update(@PathVariable("id") Long id, @RequestBody ApiConfigRequest request) {
        return Result.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @AuditLog(bizType = "API_CONFIG", operation = "DELETE", role = "SUPER_ADMIN", idArg = 0)
    public Result<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return Result.ok();
    }
}
