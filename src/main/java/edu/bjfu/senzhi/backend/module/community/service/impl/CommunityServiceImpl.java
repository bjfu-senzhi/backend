package edu.bjfu.senzhi.backend.module.community.service.impl;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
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
import edu.bjfu.senzhi.backend.module.community.entity.PostLike;
import edu.bjfu.senzhi.backend.module.community.enums.ContentTargetType;
import edu.bjfu.senzhi.backend.module.community.enums.PostCategory;
import edu.bjfu.senzhi.backend.module.community.enums.PostStatus;
import edu.bjfu.senzhi.backend.module.community.enums.ReportStatus;
import edu.bjfu.senzhi.backend.module.community.enums.ReviewAction;
import edu.bjfu.senzhi.backend.module.community.mapper.CommunityCommentMapper;
import edu.bjfu.senzhi.backend.module.community.mapper.CommunityPostMapper;
import edu.bjfu.senzhi.backend.module.community.mapper.CommunityReportMapper;
import edu.bjfu.senzhi.backend.module.community.mapper.ContentReviewMapper;
import edu.bjfu.senzhi.backend.module.community.mapper.PostLikeMapper;
import edu.bjfu.senzhi.backend.module.community.service.CommunityService;
import edu.bjfu.senzhi.backend.module.community.vo.LikeResultVO;
import edu.bjfu.senzhi.backend.module.notification.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class CommunityServiceImpl implements CommunityService {
    private final CommunityPostMapper postMapper;
    private final CommunityCommentMapper commentMapper;
    private final PostLikeMapper likeMapper;
    private final CommunityReportMapper reportMapper;
    private final ContentReviewMapper reviewMapper;
    private final NotificationService notificationService;

    public CommunityServiceImpl(CommunityPostMapper postMapper,
                                CommunityCommentMapper commentMapper,
                                PostLikeMapper likeMapper,
                                CommunityReportMapper reportMapper,
                                ContentReviewMapper reviewMapper,
                                NotificationService notificationService) {
        this.postMapper = postMapper;
        this.commentMapper = commentMapper;
        this.likeMapper = likeMapper;
        this.reportMapper = reportMapper;
        this.reviewMapper = reviewMapper;
        this.notificationService = notificationService;
    }

    @Override
    public PageResult<CommunityPost> pagePublic(PostQuery query, Long currentUserId) {
        PostQuery safeQuery = query == null ? new PostQuery() : query;
        long total = postMapper.countPublicPage(safeQuery);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L,
                    safeQuery.getSafePage(), safeQuery.getSafePageSize());
        }
        int page = safeQuery.resolveValidPage(total);
        safeQuery.setPage(page);
        return PageResult.of(postMapper.selectPublicPage(safeQuery, currentUserId),
                total, page, safeQuery.getSafePageSize());
    }

    @Override
    public PageResult<CommunityPost> pageMine(Long userId, PostQuery query) {
        PostQuery safeQuery = query == null ? new PostQuery() : query;
        long total = postMapper.countMinePage(safeQuery, userId);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L,
                    safeQuery.getSafePage(), safeQuery.getSafePageSize());
        }
        int page = safeQuery.resolveValidPage(total);
        safeQuery.setPage(page);
        return PageResult.of(postMapper.selectMinePage(safeQuery, userId),
                total, page, safeQuery.getSafePageSize());
    }

    @Override
    public PageResult<CommunityPost> pageAdmin(PostQuery query) {
        PostQuery safeQuery = query == null ? new PostQuery() : query;
        long total = postMapper.countAdminPage(safeQuery);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L,
                    safeQuery.getSafePage(), safeQuery.getSafePageSize());
        }
        int page = safeQuery.resolveValidPage(total);
        safeQuery.setPage(page);
        return PageResult.of(postMapper.selectAdminPage(safeQuery),
                total, page, safeQuery.getSafePageSize());
    }

    @Override
    public CommunityPost detail(Long id, Long currentUserId, boolean admin) {
        CommunityPost working = requirePost(id);
        if (admin || currentUserId != null && currentUserId.equals(working.getAuthorId())) {
            return working;
        }
        CommunityPost published = postMapper.selectPublicById(id, currentUserId);
        if (published == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "帖子不存在或尚未公开发布");
        }
        return published;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommunityPost create(Long userId, PostSaveRequest request) {
        validatePostRequest(request);
        CommunityPost post = new CommunityPost();
        post.setAuthorId(userId);
        post.setCategory(request.getCategory().trim());
        post.setTitle(request.getTitle().trim());
        post.setContent(request.getContent().trim());
        post.setCoverFileId(request.getCoverFileId());
        post.setRelatedObservationId(request.getRelatedObservationId());
        post.setStatus(PostStatus.DRAFT.getCode());
        postMapper.insert(post);
        if (Boolean.TRUE.equals(request.getSubmit())) {
            submitInternal(userId, post.getId());
        }
        return requirePost(post.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommunityPost update(Long userId, Long id, PostSaveRequest request) {
        validatePostRequest(request);
        CommunityPost post = requirePost(id);
        if (!userId.equals(post.getAuthorId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能修改自己发布的帖子");
        }
        if (!canEdit(post.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "当前状态不允许修改帖子");
        }
        post.setCategory(request.getCategory().trim());
        post.setTitle(request.getTitle().trim());
        post.setContent(request.getContent().trim());
        post.setCoverFileId(request.getCoverFileId());
        post.setRelatedObservationId(request.getRelatedObservationId());
        if (postMapper.updateWork(post, userId) == 0) {
            throw new BizException(ErrorCode.CONFLICT, "帖子状态已变化，请刷新后重试");
        }
        return requirePost(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long userId, Long id) {
        submitInternal(userId, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id, boolean admin) {
        requirePost(id);
        if (postMapper.markDeleted(id, userId, admin) == 0) {
            throw new BizException(ErrorCode.FORBIDDEN, "帖子不存在或无权删除");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchDeleteResult deleteBatch(Long userId, List<Long> ids, boolean admin) {
        BatchDeleteResult result = new BatchDeleteResult();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        for (Long id : ids) {
            CommunityPost post = postMapper.selectById(id);
            if (post == null) {
                result.addFailure(id, null, "帖子不存在或已删除");
            } else if (postMapper.markDeleted(id, userId, admin) > 0) {
                result.addSuccess();
            } else {
                result.addFailure(id, post.getTitle(), "无权删除该帖子");
            }
        }
        return result;
    }

    @Override
    public List<CommunityComment> comments(Long postId, Long currentUserId, boolean admin) {
        detail(postId, currentUserId, admin);
        return commentMapper.selectByPost(postId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommunityComment addComment(Long userId, Long postId, CommentCreateRequest request) {
        CommunityPost post = requirePost(postId);
        if (!isPublishedVisible(post)) {
            throw new BizException(ErrorCode.CONFLICT, "帖子尚未公开发布，不能评论");
        }
        if (request == null || request.getContent() == null || request.getContent().trim().isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "评论内容不能为空");
        }
        String content = request.getContent().trim();
        if (content.length() > 1000) {
            throw new BizException(ErrorCode.BAD_REQUEST, "评论不能超过 1000 个字符");
        }
        CommunityComment comment = new CommunityComment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setStatus("VISIBLE");
        commentMapper.insert(comment);
        return commentMapper.selectById(comment.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long userId, Long commentId, boolean admin) {
        CommunityComment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "评论不存在");
        }
        if (commentMapper.markDeleted(commentId, userId, admin) == 0) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能删除自己的评论");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchDeleteResult deleteComments(Long userId, List<Long> ids, boolean admin) {
        BatchDeleteResult result = new BatchDeleteResult();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        for (Long id : ids) {
            CommunityComment comment = commentMapper.selectById(id);
            if (comment == null) {
                result.addFailure(id, null, "评论不存在或已删除");
            } else if (commentMapper.markDeleted(id, userId, admin) > 0) {
                result.addSuccess();
            } else {
                result.addFailure(id, comment.getContent(), "无权删除该评论");
            }
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LikeResultVO toggleLike(Long userId, Long postId) {
        CommunityPost post = requirePost(postId);
        if (!isPublishedVisible(post)) {
            throw new BizException(ErrorCode.CONFLICT, "帖子尚未公开发布，不能点赞");
        }
        PostLike like = likeMapper.selectAny(postId, userId);
        boolean liked;
        if (like == null) {
            PostLike created = new PostLike();
            created.setPostId(postId);
            created.setUserId(userId);
            likeMapper.insert(created);
            liked = true;
        } else if (Integer.valueOf(1).equals(like.getIsDeleted())) {
            likeMapper.reactivate(like.getId());
            liked = true;
        } else {
            likeMapper.deactivate(like.getId());
            liked = false;
        }
        return new LikeResultVO(liked, likeMapper.countActive(postId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommunityPost review(Long operatorId, Long postId, ReviewRequest request) {
        if (request == null || request.getAction() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请选择审核操作");
        }
        ReviewAction action = ReviewAction.fromCode(request.getAction());
        if (action != ReviewAction.APPROVE && action != ReviewAction.RETURN && action != ReviewAction.TAKE_DOWN) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不支持的审核操作");
        }
        CommunityPost post = postMapper.selectByIdForUpdate(postId);
        if (post == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "帖子不存在");
        }
        String beforeStatus = post.getStatus();
        String reason = trimNullable(request.getReason(), 500);
        String afterStatus;
        String notificationTitle;
        String notificationContent;

        if (action == ReviewAction.APPROVE) {
            requireStatus(post, PostStatus.PENDING);
            if (postMapper.publish(postId) == 0) {
                throw new BizException(ErrorCode.CONFLICT, "帖子状态已变化，无法审核通过");
            }
            afterStatus = PostStatus.PUBLISHED.getCode();
            notificationTitle = "帖子审核通过";
            notificationContent = "你的帖子“" + post.getTitle() + "”已通过审核并公开发布。";
        } else if (action == ReviewAction.RETURN) {
            requireStatus(post, PostStatus.PENDING);
            if (reason == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "退回修改必须填写原因");
            }
            updatePostStatus(postId, PostStatus.RETURNED, reason);
            afterStatus = PostStatus.RETURNED.getCode();
            notificationTitle = "帖子需要补充材料";
            notificationContent = "你的帖子“" + post.getTitle() + "”已退回修改：" + reason;
        } else {
            if (PostStatus.DRAFT.getCode().equals(beforeStatus)
                    || PostStatus.TAKEN_DOWN.getCode().equals(beforeStatus)) {
                throw new BizException(ErrorCode.CONFLICT, "当前状态不能下架");
            }
            if (reason == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "下架帖子必须填写原因");
            }
            updatePostStatus(postId, PostStatus.TAKEN_DOWN, reason);
            afterStatus = PostStatus.TAKEN_DOWN.getCode();
            notificationTitle = "帖子已被下架";
            notificationContent = "你的帖子“" + post.getTitle() + "”已被下架：" + reason;
        }

        recordReview(ContentTargetType.POST, postId, action, beforeStatus, afterStatus,
                reason, operatorId);
        notificationService.send(post.getAuthorId(), "CONTENT_REVIEW", notificationTitle,
                notificationContent, "POST", postId, "#/community/mine");
        return requirePost(postId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createReport(Long userId, ReportCreateRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "举报内容不能为空");
        }
        ContentTargetType targetType = ContentTargetType.fromCode(request.getTargetType());
        if (targetType != ContentTargetType.POST && targetType != ContentTargetType.COMMENT) {
            throw new BizException(ErrorCode.BAD_REQUEST, "举报目标类型只能是 POST 或 COMMENT");
        }
        String targetTitle = validateReportTarget(targetType, request.getTargetId());
        String reason = trimNullable(request.getReason(), 500);
        if (reason == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请填写举报原因");
        }
        if (reportMapper.countPendingByReporterTarget(userId, targetType.getCode(), request.getTargetId()) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "你已举报该内容，请等待处理");
        }
        CommunityReport report = new CommunityReport();
        report.setReporterId(userId);
        report.setTargetType(targetType.getCode());
        report.setTargetId(request.getTargetId());
        report.setReason(reason);
        report.setStatus(ReportStatus.PENDING.getCode());
        report.setTargetTitle(targetTitle);
        reportMapper.insert(report);
        return report.getId();
    }

    @Override
    public PageResult<CommunityReport> pageReports(ReportQuery query) {
        ReportQuery safeQuery = query == null ? new ReportQuery() : query;
        long total = reportMapper.countPage(safeQuery);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L,
                    safeQuery.getSafePage(), safeQuery.getSafePageSize());
        }
        int page = safeQuery.resolveValidPage(total);
        safeQuery.setPage(page);
        return PageResult.of(reportMapper.selectPage(safeQuery),
                total, page, safeQuery.getSafePageSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleReport(Long operatorId, Long reportId, ReportHandleRequest request) {
        if (request == null || request.getAction() == null || request.getNote() == null
                || request.getNote().trim().isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请选择处理结果并填写处理意见");
        }
        ReviewAction action = ReviewAction.fromCode(request.getAction());
        if (action != ReviewAction.REPORT_ACCEPT && action != ReviewAction.REPORT_REJECT) {
            throw new BizException(ErrorCode.BAD_REQUEST, "举报处理动作只能是 REPORT_ACCEPT 或 REPORT_REJECT");
        }
        CommunityReport report = reportMapper.selectByIdForUpdate(reportId);
        if (report == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "举报记录不存在");
        }
        if (!ReportStatus.PENDING.getCode().equals(report.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "该举报已经处理");
        }
        String note = trimNullable(request.getNote(), 500);
        String afterStatus = action == ReviewAction.REPORT_ACCEPT
                ? ReportStatus.ACCEPTED.getCode() : ReportStatus.REJECTED.getCode();

        if (action == ReviewAction.REPORT_ACCEPT) {
            if (ContentTargetType.POST.getCode().equals(report.getTargetType())) {
                CommunityPost post = postMapper.selectByIdForUpdate(report.getTargetId());
                if (post != null && !PostStatus.TAKEN_DOWN.getCode().equals(post.getStatus())) {
                    updatePostStatus(post.getId(), PostStatus.TAKEN_DOWN, "举报成立：" + note);
                    recordReview(ContentTargetType.POST, post.getId(), ReviewAction.TAKE_DOWN,
                            post.getStatus(), PostStatus.TAKEN_DOWN.getCode(), "举报成立：" + note, operatorId);
                    notificationService.send(post.getAuthorId(), "CONTENT_REVIEW", "帖子因举报被下架",
                            "你的帖子“" + post.getTitle() + "”因举报被下架：" + note,
                            "POST", post.getId(), "#/community/mine");
                }
            } else if (ContentTargetType.COMMENT.getCode().equals(report.getTargetType())) {
                CommunityComment comment = commentMapper.selectById(report.getTargetId());
                if (comment != null && !"HIDDEN".equals(comment.getStatus())) {
                    commentMapper.markHidden(comment.getId());
                    recordReview(ContentTargetType.COMMENT, comment.getId(), ReviewAction.TAKE_DOWN,
                            comment.getStatus(), "HIDDEN", "举报成立：" + note, operatorId);
                    notificationService.send(comment.getUserId(), "CONTENT_REVIEW", "评论因举报被隐藏",
                            "你的评论因举报被隐藏：" + note, "COMMENT", comment.getId(),
                            "#/community/" + comment.getPostId());
                }
            }
        }

        if (reportMapper.updateHandle(reportId, afterStatus, operatorId, note, LocalDateTime.now()) == 0) {
            throw new BizException(ErrorCode.CONFLICT, "举报状态已变化，请刷新后重试");
        }
        recordReview(ContentTargetType.REPORT, reportId, action,
                report.getStatus(), afterStatus, note, operatorId);
        notificationService.send(report.getReporterId(), "REPORT_RESULT",
                action == ReviewAction.REPORT_ACCEPT ? "举报已受理" : "举报已驳回",
                "你提交的举报已处理：" + note, "REPORT", reportId, "#/notifications");
    }

    @Override
    public PageResult<ContentReview> pageReviews(ReviewQuery query) {
        ReviewQuery safeQuery = query == null ? new ReviewQuery() : query;
        long total = reviewMapper.countPage(safeQuery);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L,
                    safeQuery.getSafePage(), safeQuery.getSafePageSize());
        }
        int page = safeQuery.resolveValidPage(total);
        safeQuery.setPage(page);
        return PageResult.of(reviewMapper.selectPage(safeQuery),
                total, page, safeQuery.getSafePageSize());
    }

    private void submitInternal(Long userId, Long id) {
        requirePost(id);
        if (postMapper.submit(id, userId) == 0) {
            throw new BizException(ErrorCode.CONFLICT, "只有草稿或退回修改的帖子可以提交审核");
        }
    }

    private CommunityPost requirePost(Long id) {
        CommunityPost post = id == null ? null : postMapper.selectById(id);
        if (post == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "帖子不存在");
        }
        return post;
    }

    private void validatePostRequest(PostSaveRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "帖子内容不能为空");
        }
        PostCategory category = PostCategory.fromCode(request.getCategory());
        if (category == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "帖子分类不正确");
        }
        if (request.getTitle() == null || request.getTitle().trim().isEmpty()
                || request.getTitle().trim().length() > 200) {
            throw new BizException(ErrorCode.BAD_REQUEST, "标题不能为空且不能超过 200 个字符");
        }
        if (request.getContent() == null || request.getContent().trim().isEmpty()
                || request.getContent().trim().length() > 20000) {
            throw new BizException(ErrorCode.BAD_REQUEST, "正文不能为空且不能超过 20000 个字符");
        }
    }

    private boolean canEdit(String status) {
        return PostStatus.DRAFT.getCode().equals(status)
                || PostStatus.RETURNED.getCode().equals(status)
                || PostStatus.PUBLISHED.getCode().equals(status);
    }

    private boolean isPublishedVisible(CommunityPost post) {
        return post.getPublishedAt() != null
                && !PostStatus.TAKEN_DOWN.getCode().equals(post.getStatus());
    }

    private void requireStatus(CommunityPost post, PostStatus expected) {
        if (!expected.getCode().equals(post.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT,
                    "帖子当前状态为“" + post.getStatusName() + "”，不能执行该审核操作");
        }
    }

    private void updatePostStatus(Long postId, PostStatus status, String reason) {
        if (postMapper.updateStatus(postId, status.getCode(), reason) == 0) {
            throw new BizException(ErrorCode.CONFLICT, "帖子状态更新失败");
        }
    }

    private void recordReview(ContentTargetType targetType, Long targetId, ReviewAction action,
                              String beforeStatus, String afterStatus, String reason, Long operatorId) {
        ContentReview review = new ContentReview();
        review.setTargetType(targetType.getCode());
        review.setTargetId(targetId);
        review.setAction(action.getCode());
        review.setBeforeStatus(beforeStatus);
        review.setAfterStatus(afterStatus);
        review.setReason(reason);
        review.setOperatorId(operatorId);
        reviewMapper.insert(review);
    }

    private String validateReportTarget(ContentTargetType targetType, Long targetId) {
        if (targetId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "举报目标不能为空");
        }
        if (targetType == ContentTargetType.POST) {
            CommunityPost post = postMapper.selectById(targetId);
            if (post == null || !isPublishedVisible(post)) {
                throw new BizException(ErrorCode.NOT_FOUND, "被举报帖子不存在或尚未公开");
            }
            return post.getTitle();
        }
        CommunityComment comment = commentMapper.selectById(targetId);
        if (comment == null || !"VISIBLE".equals(comment.getStatus())) {
            throw new BizException(ErrorCode.NOT_FOUND, "被举报评论不存在或已隐藏");
        }
        CommunityPost post = postMapper.selectById(comment.getPostId());
        if (post == null || !isPublishedVisible(post)) {
            throw new BizException(ErrorCode.NOT_FOUND, "被举报评论所属帖子尚未公开");
        }
        return comment.getContent();
    }

    private String trimNullable(String value, int max) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new BizException(ErrorCode.BAD_REQUEST, "文字说明不能超过 " + max + " 个字符");
        }
        return trimmed;
    }
}
