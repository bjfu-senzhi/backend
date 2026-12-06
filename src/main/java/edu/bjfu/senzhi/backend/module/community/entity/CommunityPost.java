package edu.bjfu.senzhi.backend.module.community.entity;

import edu.bjfu.senzhi.backend.module.community.enums.PostCategory;
import edu.bjfu.senzhi.backend.module.community.enums.PostStatus;

import java.time.LocalDateTime;

public class CommunityPost {
    private Long id;
    private Long authorId;
    private String authorName;
    private String category;
    private String title;
    private String content;
    private Long coverFileId;
    private Long relatedObservationId;
    private String status;
    private String publishedTitle;
    private String publishedContent;
    private Long publishedCoverFileId;
    private LocalDateTime publishedAt;
    private String reviewNote;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long commentCount;
    private Long likeCount;
    private Boolean liked;

    public String getCategoryName() {
        PostCategory value = PostCategory.fromCode(category);
        return value == null ? category : value.getDisplayName();
    }

    public String getStatusName() {
        PostStatus value = PostStatus.fromCode(status);
        return value == null ? status : value.getDisplayName();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Long getCoverFileId() { return coverFileId; }
    public void setCoverFileId(Long coverFileId) { this.coverFileId = coverFileId; }
    public Long getRelatedObservationId() { return relatedObservationId; }
    public void setRelatedObservationId(Long relatedObservationId) { this.relatedObservationId = relatedObservationId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPublishedTitle() { return publishedTitle; }
    public void setPublishedTitle(String publishedTitle) { this.publishedTitle = publishedTitle; }
    public String getPublishedContent() { return publishedContent; }
    public void setPublishedContent(String publishedContent) { this.publishedContent = publishedContent; }
    public Long getPublishedCoverFileId() { return publishedCoverFileId; }
    public void setPublishedCoverFileId(Long publishedCoverFileId) { this.publishedCoverFileId = publishedCoverFileId; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }
    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer isDeleted) { this.isDeleted = isDeleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getCommentCount() { return commentCount; }
    public void setCommentCount(Long commentCount) { this.commentCount = commentCount; }
    public Long getLikeCount() { return likeCount; }
    public void setLikeCount(Long likeCount) { this.likeCount = likeCount; }
    public Boolean getLiked() { return liked; }
    public void setLiked(Boolean liked) { this.liked = liked; }
}
