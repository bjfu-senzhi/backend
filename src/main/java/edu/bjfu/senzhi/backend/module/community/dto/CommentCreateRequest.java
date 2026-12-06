package edu.bjfu.senzhi.backend.module.community.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class CommentCreateRequest {
    @NotBlank(message = "评论内容不能为空")
    @Size(max = 1000, message = "评论不能超过 1000 个字符")
    private String content;

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
