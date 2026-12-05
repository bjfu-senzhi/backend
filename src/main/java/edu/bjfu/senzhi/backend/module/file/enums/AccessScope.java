package edu.bjfu.senzhi.backend.module.file.enums;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 文件访问控制级别，取值与 sys_file.access_scope 一致。
 */
public enum AccessScope {

    /** 任何人（含未登录游客）可读。 */
    PUBLIC("PUBLIC"),
    /** 同一单位内可读；M7 提供 org_member 前仅管理员可读。 */
    ORG("ORG"),
    /** 仅上传者本人与管理员可读。 */
    PRIVATE("PRIVATE");

    private static final Map<String, AccessScope> CODE_MAP = Collections.unmodifiableMap(
            Arrays.stream(values()).collect(Collectors.toMap(AccessScope::getCode, Function.identity())));

    private final String code;

    AccessScope(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static AccessScope fromCode(String code) {
        return code == null ? null : CODE_MAP.get(code);
    }

    public static AccessScope fromCodeOrDefault(String code) {
        AccessScope scope = fromCode(code == null ? null : code.trim().toUpperCase());
        return scope == null ? PRIVATE : scope;
    }
}
