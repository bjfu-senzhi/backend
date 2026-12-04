package edu.bjfu.senzhi.backend.common.api;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.List;

public class BatchDeleteRequest {

    @NotEmpty(message = "请至少选择一条待删记录")
    @Size(max = 100, message = "单次批量删除最多支持 100 条记录")
    private List<Long> ids;

    @Size(max = 255, message = "原因说明长度不能超过 255 个字符")
    private String reason;
    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
