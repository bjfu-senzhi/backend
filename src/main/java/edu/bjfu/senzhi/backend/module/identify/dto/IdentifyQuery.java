package edu.bjfu.senzhi.backend.module.identify.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

/**
 * 识别历史查询条件（服务端分页）。
 */
public class IdentifyQuery extends PageQuery {

    /** 识别类型过滤，见 IdentifyType。 */
    private String identifyType;

    /** 任务状态过滤，见 IdentifyStatus。 */
    private String status;

    /** 文件ID过滤。 */
    private Long fileId;

    /**
     * 是否只看本人任务。默认：普通用户只能看本人，管理员可看全部；
     * 管理员传 true 时也只看本人。
     */
    private Boolean mineOnly;

    public String getIdentifyType() {
        return identifyType;
    }

    public void setIdentifyType(String identifyType) {
        this.identifyType = identifyType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public Boolean getMineOnly() {
        return mineOnly;
    }

    public void setMineOnly(Boolean mineOnly) {
        this.mineOnly = mineOnly;
    }
}
