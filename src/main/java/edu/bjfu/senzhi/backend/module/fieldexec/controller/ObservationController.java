package edu.bjfu.senzhi.backend.module.fieldexec.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.ObservationCreateRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.ObservationQuery;
import edu.bjfu.senzhi.backend.module.fieldexec.service.ObservationService;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.ObservationVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** 现场观察采集接口（M8）。 */
@RestController
@RequestMapping("/api/field/observations")
@RequireLogin
public class ObservationController {

    private final ObservationService observationService;

    public ObservationController(ObservationService observationService) {
        this.observationService = observationService;
    }

    /** 保存草稿或提交观察记录（媒体经 M4 服务入库）。 */
    @PostMapping
    @AuditLog(bizType = "OBSERVATION", operation = "SAVE", resultId = true)
    public Result<Long> save(@Valid @RequestBody ObservationCreateRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok("保存成功", observationService.save(request, user.getUserId()));
    }

    /** 分页列表。 */
    @GetMapping
    public Result<PageResult<ObservationVO>> page(@Valid ObservationQuery query) {
        LoginUser user = AuthContext.requireLoginUser();
        boolean admin = isAdmin(user);
        Long unitId = user.getOrgIds().isEmpty() ? null : user.getOrgIds().iterator().next();
        return Result.ok(observationService.page(query, unitId, admin));
    }

    /** 详情。 */
    @GetMapping("/{id}")
    public Result<ObservationVO> detail(@PathVariable Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        boolean admin = isAdmin(user);
        Long unitId = user.getOrgIds().isEmpty() ? null : user.getOrgIds().iterator().next();
        return Result.ok(observationService.detail(id, unitId, admin));
    }

    /** 逻辑删除单条。 */
    @DeleteMapping("/{id}")
    @AuditLog(bizType = "OBSERVATION", operation = "DELETE", idArg = 0)
    public Result<Void> delete(@PathVariable Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        observationService.delete(id, user.getUserId(), isAdmin(user));
        return Result.ok("已删除", null);
    }

    /** 批量逻辑删除。 */
    @PostMapping("/batch-delete")
    @AuditLog(bizType = "OBSERVATION", operation = "BATCH_DELETE")
    public Result<BatchDeleteResult> batchDelete(@Valid @RequestBody BatchDeleteRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok("批量删除完成",
                observationService.batchDelete(request.getIds(), user.getUserId(), isAdmin(user)));
    }

    private boolean isAdmin(LoginUser user) {
        return user.isSuperAdmin() || user.hasRole(RoleCode.SYS_ADMIN) || user.hasRole(RoleCode.ORG_ADMIN);
    }
}
