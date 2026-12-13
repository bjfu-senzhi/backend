package edu.bjfu.senzhi.backend.module.species.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.species.dto.SpeciesQuery;
import edu.bjfu.senzhi.backend.module.species.dto.SpeciesSaveRequest;
import edu.bjfu.senzhi.backend.module.species.entity.Species;
import edu.bjfu.senzhi.backend.module.species.entity.SpeciesRevision;
import edu.bjfu.senzhi.backend.module.species.entity.Taxon;
import edu.bjfu.senzhi.backend.module.species.service.SpeciesRevisionService;
import edu.bjfu.senzhi.backend.module.species.service.SpeciesService;
import edu.bjfu.senzhi.backend.module.species.service.TaxonService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 物种图鉴接口（M2）。
 *
 * <p>游客可浏览；EXPERT / SYS_ADMIN / SUPER_ADMIN 可维护档案；
 * 仅 SYS_ADMIN / SUPER_ADMIN 可删除与批量删除；收藏与提交修订需登录。</p>
 */
@RestController
@RequestMapping("/api/species")
public class SpeciesController {

    private final SpeciesService speciesService;
    private final TaxonService taxonService;
    private final SpeciesRevisionService revisionService;

    public SpeciesController(SpeciesService speciesService,
                             TaxonService taxonService,
                             SpeciesRevisionService revisionService) {
        this.speciesService = speciesService;
        this.taxonService = taxonService;
        this.revisionService = revisionService;
    }

    @GetMapping
    public Result<PageResult<Species>> page(@Valid SpeciesQuery query) {
        // 游客与普通用户只能看已发布物种；EXPERT/SYS_ADMIN/SUPER_ADMIN 可看草稿
        if (!canReadUnpublished(AuthContext.get())) {
            query.setStatus(1);
        }
        return Result.ok(speciesService.page(query));
    }

    @GetMapping("/{id}")
    public Result<Species> detail(@PathVariable("id") Long id) {
        LoginUser user = AuthContext.get();
        Long userId = user == null ? null : user.getUserId();
        // 先做可见性判断，避免草稿被游客通过详情页读到（也不白白增加浏览量）
        if (!canReadUnpublished(user) && speciesService.getById(id).getStatus() != 1) {
            throw new BizException(ErrorCode.NOT_FOUND, "物种不存在或已删除");
        }
        Species species = speciesService.getDetail(id, userId);
        if (species.getTaxon() != null) {
            species.getTaxon().setPath(taxonService.getPath(species.getTaxonId()));
        }
        return Result.ok(species);
    }

    @PostMapping
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.EXPERT})
    @AuditLog(bizType = "SPECIES", operation = "CREATE", resultId = true)
    public Result<Long> create(@Valid @RequestBody SpeciesSaveRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        Long id = speciesService.create(request, user.getUserId());
        return Result.ok("物种新增成功", id);
    }

    @PutMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN, RoleCode.EXPERT})
    @AuditLog(bizType = "SPECIES", operation = "UPDATE", idArg = 0)
    public Result<Void> update(@PathVariable("id") Long id,
                               @Valid @RequestBody SpeciesSaveRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        speciesService.update(id, request, user.getUserId());
        return Result.ok("物种修改成功", null);
    }

    @DeleteMapping("/{id}")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN})
    @AuditLog(bizType = "SPECIES", operation = "DELETE", idArg = 0)
    public Result<Void> delete(@PathVariable("id") Long id) {
        speciesService.delete(id);
        return Result.ok("删除成功", null);
    }

    @PostMapping("/batch-delete")
    @RequireRoles({RoleCode.SUPER_ADMIN, RoleCode.SYS_ADMIN})
    @AuditLog(bizType = "SPECIES", operation = "BATCH_DELETE")
    public Result<BatchDeleteResult> batchDelete(@Valid @RequestBody BatchDeleteRequest request) {
        return Result.ok("批量删除完成", speciesService.batchDelete(request.getIds()));
    }

    @PostMapping("/{id}/favorite")
    @RequireLogin
    public Result<Boolean> favorite(@PathVariable("id") Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        boolean favorited = speciesService.toggleFavorite(user.getUserId(), id);
        return Result.ok(favorited ? "已收藏" : "已取消收藏", favorited);
    }

    @GetMapping("/favorites/mine")
    @RequireLogin
    public Result<List<Species>> myFavorites() {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(speciesService.listFavorites(user.getUserId()));
    }

    @GetMapping("/taxa/options")
    public Result<List<Taxon>> taxonOptions() {
        return Result.ok(taxonService.getGenera());
    }

    @GetMapping("/{id}/revisions")
    public Result<List<SpeciesRevision>> revisions(@PathVariable("id") Long id) {
        List<SpeciesRevision> list = revisionService.listBySpecies(id);
        // 公众只能看到已通过的修订；待审核/已驳回仅对有权限的角色可见
        if (!canReadUnpublished(AuthContext.get())) {
            List<SpeciesRevision> approved = new java.util.ArrayList<SpeciesRevision>();
            for (SpeciesRevision revision : list) {
                if ("APPROVED".equals(revision.getStatus())) {
                    approved.add(revision);
                }
            }
            list = approved;
        }
        return Result.ok(list);
    }

    /** EXPERT / SYS_ADMIN / SUPER_ADMIN 可读取草稿与未审核修订。 */
    private boolean canReadUnpublished(LoginUser user) {
        return user != null && (user.isSuperAdmin()
                || user.hasRole(RoleCode.SYS_ADMIN)
                || user.hasRole(RoleCode.EXPERT));
    }
}
