package edu.bjfu.senzhi.backend.module.community.enums;

public enum PostStatus {
    DRAFT("DRAFT", "草稿"),
    PENDING("PENDING", "待审核"),
    PUBLISHED("PUBLISHED", "已发布"),
    RETURNED("RETURNED", "退回修改"),
    TAKEN_DOWN("TAKEN_DOWN", "已下架");

    private final String code;
    private final String displayName;

    PostStatus(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static PostStatus fromCode(String code) {
        for (PostStatus value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
