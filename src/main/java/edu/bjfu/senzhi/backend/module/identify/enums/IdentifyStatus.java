package edu.bjfu.senzhi.backend.module.identify.enums;

/**
 * 识别任务状态机：PENDING → PROCESSING → SUCCESS / FAILED。
 *
 * <p>失败任务允许通过“重试”接口新建一条任务（retry_of_task_id 指向原任务），
 * 原任务及其结果保持原样，便于追溯。</p>
 */
public enum IdentifyStatus {

    PENDING("PENDING", "待处理"),
    PROCESSING("PROCESSING", "处理中"),
    SUCCESS("SUCCESS", "成功"),
    FAILED("FAILED", "失败");

    private final String code;
    private final String displayName;

    IdentifyStatus(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static IdentifyStatus fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (IdentifyStatus status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }

    public static boolean isValid(String code) {
        return fromCode(code) != null;
    }
}
