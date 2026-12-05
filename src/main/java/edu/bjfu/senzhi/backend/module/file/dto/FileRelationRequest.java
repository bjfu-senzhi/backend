package edu.bjfu.senzhi.backend.module.file.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 文件与业务对象绑定请求。
 */
public class FileRelationRequest {

    @NotBlank(message = "业务对象类型不能为空")
    @Size(max = 64, message = "业务对象类型长度不能超过 64 个字符")
    private String bizType;

    @NotNull(message = "业务对象 ID 不能为空")
    private Long bizId;

    private Integer sortOrder;

    public String getBizType() {
        return bizType;
    }

    public void setBizType(String bizType) {
        this.bizType = bizType;
    }

    public Long getBizId() {
        return bizId;
    }

    public void setBizId(Long bizId) {
        this.bizId = bizId;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
