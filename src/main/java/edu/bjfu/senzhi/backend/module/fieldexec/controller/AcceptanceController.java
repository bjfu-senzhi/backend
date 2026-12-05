package edu.bjfu.senzhi.backend.module.fieldexec.controller;

import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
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
    public Result<AcceptanceVO> submit(@Valid @RequestBody AcceptanceSubmitRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok("验收已提交", acceptanceService.submit(request, user.getUserId()));
    }

    /** 管理者审核（通过/退回需补正/驳回）。 */
    @PostMapping("/{id}/review")
    public Result<AcceptanceVO> review(@PathVariable Long id,
                                       @Valid @RequestBody AcceptanceReviewRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok("审核完成", acceptanceService.review(id, request, user.getUserId()));
    }

    /** 分页列表。 */
    @GetMapping
    public Result<PageResult<AcceptanceVO>> page(@Valid AcceptanceQuery query) {
        LoginUser user = AuthContext.requireLoginUser();
        boolean admin = isAdmin(user);
        Long unitId = user.getOrgIds().isEmpty() ? null : user.getOrgIds().iterator().next();
        return Result.ok(acceptanceService.page(query, unitId, admin));
    }

    /** 详情。 */
    @GetMapping("/{id}")
    public Result<AcceptanceVO> detail(@PathVariable Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        boolean admin = isAdmin(user);
        Long unitId = user.getOrgIds().isEmpty() ? null : user.getOrgIds().iterator().next();
        return Result.ok(acceptanceService.detail(id, unitId, admin));
    }

    private boolean isAdmin(LoginUser user) {
        return user.isSuperAdmin() || user.hasRole(RoleCode.SYS_ADMIN) || user.hasRole(RoleCode.ORG_ADMIN);
    }
}
