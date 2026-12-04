package edu.bjfu.senzhi.backend.common.security;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;

public final class AuthContext {
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private AuthContext() {}

    public static void set(LoginUser loginUser) {
        if  (loginUser == null) {
            HOLDER.remove();
            return;
        }
        HOLDER.set(loginUser);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static LoginUser requireLoginUser() {
        LoginUser loginUser = HOLDER.get();
        if (loginUser == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser;
    }

    public static Long getCurrentUserId() {
        return requireLoginUser().getUserId();
    }

    public static Long getCurrentUserIdOrNull() {
        LoginUser loginUser = HOLDER.get();
        return loginUser == null ? null : loginUser.getUserId();
    }

    public static boolean isSuperAdmin() {
        LoginUser loginUser = HOLDER.get();
        return loginUser != null && loginUser.isSuperAdmin();
    }

    public static boolean hasRole(RoleCode roleCode) {
        LoginUser loginUser = HOLDER.get();
        return loginUser != null && loginUser.hasRole(roleCode);
    }

    public static boolean hasAnyRole(RoleCode... roleCodes) {
        LoginUser loginUser = HOLDER.get();
        return loginUser != null && loginUser.hasAnyRole(roleCodes);
    }

    public static void clear() {
        HOLDER.remove();
    }
}
