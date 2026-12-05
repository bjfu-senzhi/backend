package edu.bjfu.senzhi.backend.module.species.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import java.util.Map;

/**
 * 提交物种资料修订请求。changes 只包含需要修改的字段（camelCase 键）。
 */
public class RevisionApplyRequest {

    @NotNull(message = "物种ID不能为空")
    private Long speciesId;

    @NotBlank(message = "修订理由不能为空")
    @Size(max = 255, message = "修订理由长度不能超过 255")
    private String reason;

    @NotNull(message = "修订内容不能为空")
    private Map<String, String> changes;

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Map<String, String> getChanges() {
        return changes;
    }

    public void setChanges(Map<String, String> changes) {
        this.changes = changes;
    }
}
