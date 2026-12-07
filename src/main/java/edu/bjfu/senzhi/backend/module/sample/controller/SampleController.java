package edu.bjfu.senzhi.backend.module.sample.controller;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.sample.dto.SampleCreateRequest;
import edu.bjfu.senzhi.backend.module.sample.dto.SampleQuery;
import edu.bjfu.senzhi.backend.module.sample.service.SampleService;
import edu.bjfu.senzhi.backend.module.sample.vo.SampleStatsVO;
import edu.bjfu.senzhi.backend.module.sample.vo.SampleVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 样本中心接口（M4）。
 *
 * <p>保存样本幂等：同一 fileId 重复提交返回同一样本 ID。
 * 列表默认只返回本人样本，管理员可查看全部。</p>
 */
@RestController
@RequestMapping("/api/samples")
@RequireLogin
public class SampleController {

    private final SampleService sampleService;

    public SampleController(SampleService sampleService) {
        this.sampleService = sampleService;
    }

    /** 保存样本（保存观察 / 识别结果转存 / 直接上传）。 */
    @PostMapping
    public Result<Long> save(@Valid @RequestBody SampleCreateRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok("样本已保存", sampleService.save(request, user.getUserId()));
    }

    /** 样本列表：支持介质、来源、物种、待鉴定、备注关键词筛选。 */
    @GetMapping
    public Result<PageResult<SampleVO>> page(@Valid SampleQuery query) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(sampleService.page(query, user.getUserId(), isAdmin(user)));
    }

    /** 样本统计：总量、图像/音频、待鉴定与按物种明细。 */
    @GetMapping("/stats")
    public Result<SampleStatsVO> stats(@RequestParam(value = "speciesIds", required = false) List<Long> speciesIds) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(sampleService.stats(speciesIds, user.getUserId(), isAdmin(user)));
    }

    /** 样本详情。 */
    @GetMapping("/{id}")
    public Result<SampleVO> detail(@PathVariable Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(sampleService.detail(id, user.getUserId(), isAdmin(user)));
    }

    /** 逻辑删除单个样本。 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        sampleService.delete(id, user.getUserId(), isAdmin(user));
        return Result.ok("样本已删除", null);
    }

    /** 批量逻辑删除，回执包含成功数、失败数与失败原因。 */
    @PostMapping("/batch-delete")
    public Result<BatchDeleteResult> batchDelete(@Valid @RequestBody BatchDeleteRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok("批量删除完成", sampleService.batchDelete(request, user.getUserId(), isAdmin(user)));
    }

    private boolean isAdmin(LoginUser user) {
        return user.isSuperAdmin() || user.hasRole(RoleCode.SYS_ADMIN);
    }
}
