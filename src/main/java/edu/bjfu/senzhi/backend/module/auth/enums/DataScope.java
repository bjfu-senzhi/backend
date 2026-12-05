package edu.bjfu.senzhi.backend.module.auth.enums;

/**
 * 角色默认数据范围，取值与 sys_role.data_scope 一致。
 */
public enum DataScope {

    ALL("ALL", "全系统"),
    PLATFORM("PLATFORM", "平台级"),
    ORG("ORG", "本单位"),
    ASSIGNED("ASSIGNED", "仅已分派"),
    SELF("SELF", "仅本人");

    private final String code;
    private final String displayName;

    DataScope(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static DataScope fromCode(String code) {
        if (code == null || code.isEmpty()) {
            return null;
        }
        for (DataScope scope : values()) {
            if (scope.code.equals(code)) {
                return scope;
            }
        }
        return null;
    }
}
