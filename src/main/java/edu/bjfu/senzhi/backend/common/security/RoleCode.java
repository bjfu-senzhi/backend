package edu.bjfu.senzhi.backend.common.security;

//RoleCode.java（6 类系统角色枚举）
//设计目的：统一全系统角色编码，杜绝在拦截器、Service 和 @RequireRoles 中手写魔法字符串。
//表结构对齐：编码必须与 01_schema.sql 的 sys_role.role_code 及 01_auth_seed.sql 完全一致：
//SUPER_ADMIN（超级管理员）
//SYS_ADMIN（系统管理员）
//ORG_ADMIN（单位管理者）
//FIELD_WORKER（作业人员）
//EXPERT（认证专家）
//USER（注册用户）
//        (注：游客为未登录态，不设数据库角色编码)
//建议字段与方法：每个枚举项带 code（如 "SUPER_ADMIN"）和 displayName（中文名），并提供 getCode()、getDisplayName()，以及按编码查找的 fromCode(String code)（可选，找不到可返回 null 或抛 BizException）

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public enum RoleCode {
    SUPER_ADMIN("SUPER_ADMIN", "超级管理员"),
    SYS_ADMIN("SYS_ADMIN", "系统管理员"),
    ORG_ADMIN("ORG_ADMIN", "单位管理者"),
    FIELD_WORKER("FIELD_WORKER", "作业人员"),
    EXPERT("EXPERT", "认证专家"),
    USER("USER", "注册用户");

    private static final Map<String, RoleCode> CODE_MAP = Collections.unmodifiableMap(
            Arrays.stream(values()).collect(Collectors.toMap(RoleCode::getCode, Function.identity()))
    );

    private final String code;
    private final String displayName;

    RoleCode(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static RoleCode fromCode(String code) {
        if (code == null || code.isEmpty()) {
            return null;
        }
        return CODE_MAP.get(code);
    }

    public static RoleCode fromCodeOrThrow(String code) {
        RoleCode roleCode = fromCode(code);
        if (roleCode == null) {
            throw new IllegalArgumentException("非法角色编码: " + code);
        }
        return roleCode;
    }

    public static boolean isValid(String code) {
        return fromCode(code) != null;
    }
}
