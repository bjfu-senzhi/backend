package edu.bjfu.senzhi.backend.module.fieldexec.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

/** 现场观察记录查询条件。 */
public class ObservationQuery extends PageQuery {

    private Long taskId;
    private Long siteId;
    private String status;
    private String identifyStatus;
    private Long executorId;
    private String keyword;

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public Long getSiteId() { return siteId; }
    public void setSiteId(Long siteId) { this.siteId = siteId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getIdentifyStatus() { return identifyStatus; }
    public void setIdentifyStatus(String identifyStatus) { this.identifyStatus = identifyStatus; }
    public Long getExecutorId() { return executorId; }
    public void setExecutorId(Long executorId) { this.executorId = executorId; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
}
