package edu.bjfu.senzhi.backend.module.fieldexec.dto;

/** 成果验收提交请求。 */
public class AcceptanceSubmitRequest {

    private Long taskId;
    private String taskSnapshotVer;
    private Long unitId;
    /**
     * 期望服务端核验的完整性结论（仅供前端提示，服务端会重新核验，不轻信传入值）：
     * 全部必到点完成、材料齐全。
     */
    private Boolean allRequiredSitesDone;
    private Boolean materialComplete;
    /** 是否有管理者批准的例外（需附 exceptionProof）。 */
    private Boolean exceptionApproved;
    private String exceptionProof;
    private String remark;

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public String getTaskSnapshotVer() { return taskSnapshotVer; }
    public void setTaskSnapshotVer(String taskSnapshotVer) { this.taskSnapshotVer = taskSnapshotVer; }
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
    public Boolean getAllRequiredSitesDone() { return allRequiredSitesDone; }
    public void setAllRequiredSitesDone(Boolean allRequiredSitesDone) { this.allRequiredSitesDone = allRequiredSitesDone; }
    public Boolean getMaterialComplete() { return materialComplete; }
    public void setMaterialComplete(Boolean materialComplete) { this.materialComplete = materialComplete; }
    public Boolean getExceptionApproved() { return exceptionApproved; }
    public void setExceptionApproved(Boolean exceptionApproved) { this.exceptionApproved = exceptionApproved; }
    public String getExceptionProof() { return exceptionProof; }
    public void setExceptionProof(String exceptionProof) { this.exceptionProof = exceptionProof; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
