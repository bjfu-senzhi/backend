package edu.bjfu.senzhi.backend.module.identify.engine;

/**
 * 识别引擎入参。
 *
 * <p>刻意不包含文件字节内容：模拟引擎只需要 fileId 作为稳定种子即可复现结果，
 * 真实引擎接入时再由 M1 的 FileService 按 fileId 取流，避免本模块直接读 sys_file。</p>
 */
public class RecognitionRequest {

    private Long fileId;
    private String identifyType;
    private Integer targetCount;
    /** 演示用：强制走失败分支。 */
    private boolean simulateFail;

    public RecognitionRequest() {
    }

    public RecognitionRequest(Long fileId, String identifyType, Integer targetCount, boolean simulateFail) {
        this.fileId = fileId;
        this.identifyType = identifyType;
        this.targetCount = targetCount;
        this.simulateFail = simulateFail;
    }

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

    public boolean isSimulateFail() {
        return simulateFail;
    }

    public void setSimulateFail(boolean simulateFail) {
        this.simulateFail = simulateFail;
    }
}
