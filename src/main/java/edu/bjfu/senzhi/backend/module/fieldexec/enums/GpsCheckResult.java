package edu.bjfu.senzhi.backend.module.fieldexec.enums;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** GPS 到达核验结果枚举。 */
public enum GpsCheckResult {
    PENDING("PENDING", "待核验"),
    ARRIVED("ARRIVED", "已到达"),
    NOT_ARRIVED("NOT_ARRIVED", "未到达"),
    LOW_ACCURACY("LOW_ACCURACY", "精度不足"),
    EXCEPTION("EXCEPTION", "人工补位/例外");

    private static final Map<String, GpsCheckResult> CODE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(GpsCheckResult::getCode, Function.identity()));

    private final String code;
    private final String displayName;

    GpsCheckResult(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static GpsCheckResult fromCode(String code) {
        return code == null ? null : CODE_MAP.get(code);
    }
}
