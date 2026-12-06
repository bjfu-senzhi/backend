package edu.bjfu.senzhi.backend.module.community.enums;

public enum ReportStatus {
    PENDING("PENDING", "待处理"),
    ACCEPTED("ACCEPTED", "已受理"),
    REJECTED("REJECTED", "已驳回");

    private final String code;
    private final String displayName;

    ReportStatus(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static ReportStatus fromCode(String code) {
        for (ReportStatus value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
