package edu.bjfu.senzhi.backend.module.community.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class PostSaveRequest {
    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过 200 个字符")
    private String title;

    @NotBlank(message = "请选择帖子分类")
    private String category;

    @NotBlank(message = "正文不能为空")
    @Size(max = 20000, message = "正文不能超过 20000 个字符")
    private String content;

    private Long coverFileId;
    private Long relatedObservationId;
    private Boolean submit;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Long getCoverFileId() { return coverFileId; }
    public void setCoverFileId(Long coverFileId) { this.coverFileId = coverFileId; }
    public Long getRelatedObservationId() { return relatedObservationId; }
    public void setRelatedObservationId(Long relatedObservationId) { this.relatedObservationId = relatedObservationId; }
    public Boolean getSubmit() { return submit; }
    public void setSubmit(Boolean submit) { this.submit = submit; }
}
