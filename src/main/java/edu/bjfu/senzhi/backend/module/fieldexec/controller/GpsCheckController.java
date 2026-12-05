package edu.bjfu.senzhi.backend.module.fieldexec.controller;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.GpsCheckRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.service.GpsCheckService;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.GpsCheckVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * GPS 到达核验接口（M8）。
 *
 * <p>移动端上报定位 → 服务端核验是否到达现场 → 返回核验结果。
 * 人工补位不标记为 GPS 实测，原始值与修正值分别保存。</p>
 */
@RestController
@RequestMapping("/api/field/gps-checks")
@RequireLogin
public class GpsCheckController {

    private final GpsCheckService gpsCheckService;

    public GpsCheckController(GpsCheckService gpsCheckService) {
        this.gpsCheckService = gpsCheckService;
    }

    /** 上报定位并核验到达。 */
    @PostMapping
    public Result<GpsCheckVO> check(@Valid @RequestBody GpsCheckRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok("核验完成", gpsCheckService.check(request, user.getUserId()));
    }

    /** 核验日志分页列表。 */
    @GetMapping
    public Result<PageResult<GpsCheckVO>> page(PageQuery query,
                                               @RequestParam(value = "taskId", required = false) Long taskId,
                                               @RequestParam(value = "checkResult", required = false) String checkResult,
                                               @RequestParam(value = "executorId", required = false) Long executorId) {
        LoginUser user = AuthContext.requireLoginUser();
        boolean admin = isAdmin(user);
        Long unitId = user.getOrgIds().isEmpty() ? null : user.getOrgIds().iterator().next();
        return Result.ok(gpsCheckService.page(query, taskId, checkResult, executorId, unitId, admin));
    }

    /** 核验详情。 */
    @GetMapping("/{id}")
    public Result<GpsCheckVO> detail(@PathVariable Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        boolean admin = isAdmin(user);
        Long unitId = user.getOrgIds().isEmpty() ? null : user.getOrgIds().iterator().next();
        return Result.ok(gpsCheckService.detail(id, unitId, admin));
    }

    private boolean isAdmin(LoginUser user) {
        return user.isSuperAdmin() || user.hasRole(RoleCode.SYS_ADMIN) || user.hasRole(RoleCode.ORG_ADMIN);
    }
}
