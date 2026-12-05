package edu.bjfu.senzhi.backend.module.fieldexec.enums;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 成果验收状态。 */
public enum AcceptanceStatus {
    DRAFT("DRAFT", "草稿"),
    SUBMITTED("SUBMITTED", "已提交待验收"),
    NEED_FIX("NEED_FIX", "需补正"),
    APPROVED("APPROVED", "已通过"),
    REJECTED("REJECTED", "已驳回");

    private static final Map<String, AcceptanceStatus> CODE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(AcceptanceStatus::getCode, Function.identity()));

    private final String code;
    private final String displayName;

    AcceptanceStatus(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() { return code; }
    public String getDisplayName() { return displayName; }

    public static AcceptanceStatus fromCode(String code) {
        return code == null ? null : CODE_MAP.get(code);
    }
}
