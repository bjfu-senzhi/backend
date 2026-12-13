package edu.bjfu.senzhi.backend.module.community.controller;

import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.community.dto.CommentCreateRequest;
import edu.bjfu.senzhi.backend.module.community.dto.PostQuery;
import edu.bjfu.senzhi.backend.module.community.dto.PostSaveRequest;
import edu.bjfu.senzhi.backend.module.community.dto.ReportCreateRequest;
import edu.bjfu.senzhi.backend.module.community.dto.ReportHandleRequest;
import edu.bjfu.senzhi.backend.module.community.dto.ReportQuery;
import edu.bjfu.senzhi.backend.module.community.dto.ReviewQuery;
import edu.bjfu.senzhi.backend.module.community.dto.ReviewRequest;
import edu.bjfu.senzhi.backend.module.community.entity.CommunityComment;
import edu.bjfu.senzhi.backend.module.community.entity.CommunityPost;
import edu.bjfu.senzhi.backend.module.community.entity.CommunityReport;
import edu.bjfu.senzhi.backend.module.community.entity.ContentReview;
import edu.bjfu.senzhi.backend.module.community.service.CommunityService;
import edu.bjfu.senzhi.backend.module.community.vo.LikeResultVO;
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

@RestController
@RequestMapping("/api/community")
public class CommunityController {
    private final CommunityService communityService;

    public CommunityController(CommunityService communityService) {
        this.communityService = communityService;
    }

    @GetMapping("/posts")
    public Result<PageResult<CommunityPost>> publicPosts(@Valid PostQuery query) {
        return Result.ok(communityService.pagePublic(query, AuthContext.getCurrentUserIdOrNull()));
    }

    @GetMapping("/posts/{id}")
    public Result<CommunityPost> detail(@PathVariable Long id) {
        LoginUser user = AuthContext.get();
        return Result.ok(communityService.detail(id,
                user == null ? null : user.getUserId(), isAdmin(user)));
    }

    @GetMapping("/posts/{id}/comments")
    public Result<List<CommunityComment>> comments(@PathVariable Long id) {
        LoginUser user = AuthContext.get();
        return Result.ok(communityService.comments(id,
                user == null ? null : user.getUserId(), isAdmin(user)));
    }

    @PostMapping("/posts")
    @RequireLogin
    @AuditLog(bizType = "COMMUNITY_POST", operation = "CREATE")
    public Result<CommunityPost> create(@Valid @RequestBody PostSaveRequest request) {
        Long userId = AuthContext.getCurrentUserId();
        return Result.ok("帖子已保存", communityService.create(userId, request));
    }

    @PutMapping("/posts/{id}")
    @RequireLogin
    @AuditLog(bizType = "COMMUNITY_POST", operation = "UPDATE", idArg = 0)
    public Result<CommunityPost> update(@PathVariable Long id,
                                        @Valid @RequestBody PostSaveRequest request) {
        return Result.ok("帖子已更新", communityService.update(AuthContext.getCurrentUserId(), id, request));
    }

    @PostMapping("/posts/{id}/submit")
    @RequireLogin
    @AuditLog(bizType = "COMMUNITY_POST", operation = "SUBMIT", idArg = 0)
    public Result<Void> submit(@PathVariable Long id) {
        communityService.submit(AuthContext.getCurrentUserId(), id);
        return Result.ok("帖子已提交审核", null);
    }

    @GetMapping("/my/posts")
    @RequireLogin
    public Result<PageResult<CommunityPost>> myPosts(@Valid PostQuery query) {
        return Result.ok(communityService.pageMine(AuthContext.getCurrentUserId(), query));
    }

    @DeleteMapping("/posts/{id}")
    @RequireLogin
    @AuditLog(bizType = "COMMUNITY_POST", operation = "DELETE", idArg = 0)
    public Result<Void> delete(@PathVariable Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        communityService.delete(user.getUserId(), id, isAdmin(user));
        return Result.ok();
    }

    @PostMapping("/posts/batch-delete")
    @RequireLogin
    @AuditLog(bizType = "COMMUNITY_POST", operation = "BATCH_DELETE")
    public Result<BatchDeleteResult> batchDeletePosts(@Valid @RequestBody BatchDeleteRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(communityService.deleteBatch(user.getUserId(), request.getIds(), isAdmin(user)));
    }

    @PostMapping("/posts/{id}/comments")
    @RequireLogin
    public Result<CommunityComment> addComment(@PathVariable Long id,
                                               @Valid @RequestBody CommentCreateRequest request) {
        return Result.ok("评论已发布",
                communityService.addComment(AuthContext.getCurrentUserId(), id, request));
    }

    @DeleteMapping("/comments/{id}")
    @RequireLogin
    public Result<Void> deleteComment(@PathVariable Long id) {
        LoginUser user = AuthContext.requireLoginUser();
        communityService.deleteComment(user.getUserId(), id, isAdmin(user));
        return Result.ok();
    }

    @PostMapping("/comments/batch-delete")
    @RequireLogin
    @AuditLog(bizType = "COMMUNITY_COMMENT", operation = "BATCH_DELETE")
    public Result<BatchDeleteResult> batchDeleteComments(@Valid @RequestBody BatchDeleteRequest request) {
        LoginUser user = AuthContext.requireLoginUser();
        return Result.ok(communityService.deleteComments(
                user.getUserId(), request.getIds(), isAdmin(user)));
    }

    @PostMapping("/posts/{id}/like")
    @RequireLogin
    public Result<LikeResultVO> toggleLike(@PathVariable Long id) {
        return Result.ok(communityService.toggleLike(AuthContext.getCurrentUserId(), id));
    }

    @PostMapping("/reports")
    @RequireLogin
    @AuditLog(bizType = "COMMUNITY_REPORT", operation = "CREATE", resultId = true)
    public Result<Long> report(@Valid @RequestBody ReportCreateRequest request) {
        return Result.ok("举报已提交",
                communityService.createReport(AuthContext.getCurrentUserId(), request));
    }

    @GetMapping("/admin/posts")
    @RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
    public Result<PageResult<CommunityPost>> adminPosts(@Valid PostQuery query) {
        return Result.ok(communityService.pageAdmin(query));
    }

    @PostMapping("/admin/posts/{id}/review")
    @RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
    @AuditLog(bizType = "COMMUNITY_POST", operation = "REVIEW", idArg = 0)
    public Result<CommunityPost> review(@PathVariable Long id,
                                        @Valid @RequestBody ReviewRequest request) {
        return Result.ok("审核操作已完成",
                communityService.review(AuthContext.getCurrentUserId(), id, request));
    }

    @GetMapping("/admin/reports")
    @RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
    public Result<PageResult<CommunityReport>> reports(@Valid ReportQuery query) {
        return Result.ok(communityService.pageReports(query));
    }

    @PostMapping("/admin/reports/{id}/handle")
    @RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
    @AuditLog(bizType = "COMMUNITY_REPORT", operation = "HANDLE", idArg = 0)
    public Result<Void> handleReport(@PathVariable Long id,
                                     @Valid @RequestBody ReportHandleRequest request) {
        communityService.handleReport(AuthContext.getCurrentUserId(), id, request);
        return Result.ok("举报处理完成", null);
    }

    @GetMapping("/admin/reviews")
    @RequireRoles({RoleCode.SYS_ADMIN, RoleCode.SUPER_ADMIN})
    public Result<PageResult<ContentReview>> reviews(@Valid ReviewQuery query) {
        return Result.ok(communityService.pageReviews(query));
    }

    private boolean isAdmin(LoginUser user) {
        return user != null && (user.isSuperAdmin() || user.hasRole(RoleCode.SYS_ADMIN));
    }
}
