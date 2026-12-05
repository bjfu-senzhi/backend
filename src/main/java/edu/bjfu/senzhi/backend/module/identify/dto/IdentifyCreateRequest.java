package edu.bjfu.senzhi.backend.module.identify.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 创建识别任务请求。
 *
 * <p>上传动作只产生 sys_file 记录（M1 负责），本接口只接收 fileId，
 * 因此一个文件可以反复创建识别任务，但不会因为识别而多出样本记录。</p>
 */
public class IdentifyCreateRequest {

    @NotNull(message = "文件ID不能为空")
    @Min(value = 1, message = "文件ID不合法")
    private Long fileId;

    /** 见 IdentifyType：ANIMAL / PLANT / INDIVIDUAL / DRONE_COUNT / AUDIO。 */
    @NotBlank(message = "识别类型不能为空")
    private String identifyType;

    /** 目标数量，仅 DRONE_COUNT 使用；为空时由模拟引擎自行给定。 */
    @Min(value = 1, message = "目标数量至少为 1")
    @Max(value = 100, message = "单次计数目标不超过 100 个")
    private Integer targetCount;

    /**
     * 演示用开关：仅 MOCK 引擎生效，置 true 时任务必定失败并写入 error_msg，
     * 用于验收“失败 → 重试”链路，正式环境请勿传。
     */
    private Boolean simulateFail;

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public String getIdentifyType() {
        return identifyType;
    }

    public void setIdentifyType(String identifyType) {
        this.identifyType = identifyType;
    }

    public Integer getTargetCount() {
        return targetCount;
    }

    public void setTargetCount(Integer targetCount) {
        this.targetCount = targetCount;
    }

    public Boolean getSimulateFail() {
        return simulateFail;
    }

    public void setSimulateFail(Boolean simulateFail) {
        this.simulateFail = simulateFail;
    }
}
