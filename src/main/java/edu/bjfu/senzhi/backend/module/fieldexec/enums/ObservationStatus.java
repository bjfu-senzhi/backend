package edu.bjfu.senzhi.backend.module.fieldexec.enums;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 现场观察记录状态。 */
public enum ObservationStatus {
    DRAFT("DRAFT", "草稿"),
    SUBMITTED("SUBMITTED", "已提交"),
    NEED_FIX("NEED_FIX", "需补正"),
    APPROVED("APPROVED", "已通过");

    private static final Map<String, ObservationStatus> CODE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(ObservationStatus::getCode, Function.identity()));

    private final String code;
    private final String displayName;

    ObservationStatus(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() { return code; }
    public String getDisplayName() { return displayName; }

    public static ObservationStatus fromCode(String code) {
        return code == null ? null : CODE_MAP.get(code);
    }
}
