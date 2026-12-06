package edu.bjfu.senzhi.backend.module.community.dto;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.List;

public class IdsRequest {
    @NotEmpty(message = "请至少选择一条记录")
    @Size(max = 100, message = "单次最多处理 100 条记录")
    private List<Long> ids;

    public List<Long> getIds() { return ids; }
    public void setIds(List<Long> ids) { this.ids = ids; }
}
