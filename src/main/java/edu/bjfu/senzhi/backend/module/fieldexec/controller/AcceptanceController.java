package edu.bjfu.senzhi.backend.module.fieldexec.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceQuery;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceReviewRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceSubmitRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.service.AcceptanceService;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.AcceptanceVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** 成果验收接口（M8）。 */
@RestController
@RequestMapping("/api/field/acceptances")
@RequireLogin
public class AcceptanceController {

    private final AcceptanceService acceptanceService;

    public AcceptanceController(AcceptanceService acceptanceService) {
        this.acceptanceService = acceptanceService;
    }

    /** 提交验收（服务端核验必到点与材料完整性）。 */
    @PostMapping("/submit")
    @AuditLog(bizType = "ACCEPTANCE", operation = "SUBMIT")
    public Result<AcceptanceVO> submit(@Valid @RequestBody AcceptanceSubmitRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok("验收已提交", acceptanceService.submit(request, user.getUserId()));
    }

    /** 管理者审核（通过/退回需补正/驳回）。 */
    @RequireRoles(RoleCode.ORG_ADMIN)
    @PostMapping("/{id}/review")
    @AuditLog(bizType = "ACCEPTANCE", operation = "REVIEW", idArg = 0, role = "ORG_ADMIN")
    public Result<AcceptanceVO> review(@PathVariable("id") Long id,
                                       @Valid @RequestBody AcceptanceReviewRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok("审核完成", acceptanceService.review(id, request, user.getUserId()));
    }

    @RequireRoles(RoleCode.ORG_ADMIN)
    @PostMapping("/tasks/{taskId}/exceptions/{id}")
    public Result<Void> resolveException(@PathVariable("taskId") long taskId, @PathVariable("id") long id,
                                         @RequestBody AcceptanceReviewRequest request) {
        acceptanceService.resolveException(taskId, id, request);
        return Result.ok();
    }

    /** 分页列表。 */
    @GetMapping
    public Result<PageResult<AcceptanceVO>> page(@Valid AcceptanceQuery query) {
        return Result.ok(acceptanceService.page(query));
    }

    /** 详情。 */
    @GetMapping("/{id}")
    public Result<AcceptanceVO> detail(@PathVariable("id") Long id) {
        return Result.ok(acceptanceService.detail(id));
    }

}
