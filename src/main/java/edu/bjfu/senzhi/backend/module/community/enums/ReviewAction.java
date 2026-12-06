package edu.bjfu.senzhi.backend.module.community.enums;

public enum ReviewAction {
    APPROVE("APPROVE", "审核通过"),
    RETURN("RETURN", "退回修改"),
    TAKE_DOWN("TAKE_DOWN", "下架"),
    REPORT_ACCEPT("REPORT_ACCEPT", "举报成立"),
    REPORT_REJECT("REPORT_REJECT", "举报驳回");

    private final String code;
    private final String displayName;

    ReviewAction(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static ReviewAction fromCode(String code) {
        for (ReviewAction value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
