package edu.bjfu.senzhi.backend.module.fieldexec.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

/** 成果验收查询条件。 */
public class AcceptanceQuery extends PageQuery {
    private Long taskId;
    private String status;

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
