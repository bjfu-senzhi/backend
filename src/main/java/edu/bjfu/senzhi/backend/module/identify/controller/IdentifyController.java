package edu.bjfu.senzhi.backend.module.identify.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyCreateRequest;
import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyQuery;
import edu.bjfu.senzhi.backend.module.identify.service.IdentifyService;
import edu.bjfu.senzhi.backend.module.identify.vo.IdentifyTaskVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 识图 / 知音任务接口（M4）。
 *
 * <p>统一前缀 /api，响应体为 {code,message,data}；任务默认为同步执行，
 * 前端拿到 taskId 后可直接查询详情，若开启异步则按 1s 轮询。</p>
 */
@RestController
@RequestMapping("/api/identify/tasks")
@RequireLogin
public class IdentifyController {

    private final IdentifyService identifyService;

    public IdentifyController(IdentifyService identifyService) {
        this.identifyService = identifyService;
    }

    /** 创建识别任务（图片识别 / 声音辨识共用）。 */
    @PostMapping
    @AuditLog(bizType = "IDENTIFY_TASK", operation = "CREATE", resultId = true)
    public Result<Long> create(@Valid @RequestBody IdentifyCreateRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        Long taskId = identifyService.create(request, user.getUserId());
        return Result.ok("识别任务已创建", taskId);
    }

    /** 任务详情（含候选结果与模拟标识）。 */
    @GetMapping("/{id}")
    public Result<IdentifyTaskVO> detail(@PathVariable Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(identifyService.getDetail(id, user.getUserId(), isAdmin(user)));
    }

    /** 识别历史分页：普通用户只看本人，管理员可看全部。 */
    @GetMapping
    public Result<PageResult<IdentifyTaskVO>> page(@Valid IdentifyQuery query) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(identifyService.page(query, user.getUserId(), isAdmin(user)));
    }

    /** 失败任务重试：新建任务并保留原任务与原结果。 */
    @PostMapping("/{id}/retry")
    @AuditLog(bizType = "IDENTIFY_TASK", operation = "RETRY", idArg = 0)
    public Result<IdentifyTaskVO> retry(@PathVariable Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok("已创建重试任务", identifyService.retry(id, user.getUserId(), isAdmin(user)));
    }

    private boolean isAdmin(LoginUser user) {
        return user.isSuperAdmin() || user.hasRole(RoleCode.SYS_ADMIN);
    }
}
