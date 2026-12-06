package edu.bjfu.senzhi.backend.module.community.enums;

public enum PostCategory {
    OBSERVATION("OBSERVATION", "观察笔记"),
    SCIENCE("SCIENCE", "科普分享"),
    IDENTIFY("IDENTIFY", "求鉴定");

    private final String code;
    private final String displayName;

    PostCategory(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static PostCategory fromCode(String code) {
        for (PostCategory value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
