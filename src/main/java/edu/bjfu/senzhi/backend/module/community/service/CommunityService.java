package edu.bjfu.senzhi.backend.module.community.service;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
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
import edu.bjfu.senzhi.backend.module.community.vo.LikeResultVO;

import java.util.List;

public interface CommunityService {
    PageResult<CommunityPost> pagePublic(PostQuery query, Long currentUserId);
    PageResult<CommunityPost> pageMine(Long userId, PostQuery query);
    PageResult<CommunityPost> pageAdmin(PostQuery query);
    CommunityPost detail(Long id, Long currentUserId, boolean admin);
    CommunityPost create(Long userId, PostSaveRequest request);
    CommunityPost update(Long userId, Long id, PostSaveRequest request);
    void submit(Long userId, Long id);
    void delete(Long userId, Long id, boolean admin);
    BatchDeleteResult deleteBatch(Long userId, List<Long> ids, boolean admin);

    List<CommunityComment> comments(Long postId, Long currentUserId, boolean admin);
    CommunityComment addComment(Long userId, Long postId, CommentCreateRequest request);
    void deleteComment(Long userId, Long commentId, boolean admin);
    BatchDeleteResult deleteComments(Long userId, List<Long> ids, boolean admin);
    LikeResultVO toggleLike(Long userId, Long postId);

    CommunityPost review(Long operatorId, Long postId, ReviewRequest request);
    Long createReport(Long userId, ReportCreateRequest request);
    PageResult<CommunityReport> pageReports(ReportQuery query);
    void handleReport(Long operatorId, Long reportId, ReportHandleRequest request);
    PageResult<ContentReview> pageReviews(ReviewQuery query);
}
