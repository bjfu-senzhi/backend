package edu.bjfu.senzhi.backend.module.identify.dto;

/**
 * 识别任务的跨模块只读快照（不含候选结果与文件明细）。
 *
 * <p>sample 模块在“识别转存样本”时需要确认任务归属、状态与类型，
 * 但按模块隔离规范不能直接注入 identify 的 Mapper，因此通过
 * {@code IdentifyTaskLookupService} 拿到这个精简对象。</p>
 */
public class IdentifyTaskSnapshot {

    private Long id;

    private Long userId;

    /** ANIMAL / PLANT / INDIVIDUAL / DRONE_COUNT / AUDIO。 */
    private String identifyType;

    /** PENDING / PROCESSING / SUCCESS / FAILED。 */
    private String status;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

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
}
