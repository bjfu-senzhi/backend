package edu.bjfu.senzhi.backend.module.community.enums;

public enum ContentTargetType {
    POST("POST", "帖子"),
    COMMENT("COMMENT", "评论"),
    REPORT("REPORT", "举报");

    private final String code;
    private final String displayName;

    ContentTargetType(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static ContentTargetType fromCode(String code) {
        for (ContentTargetType value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
