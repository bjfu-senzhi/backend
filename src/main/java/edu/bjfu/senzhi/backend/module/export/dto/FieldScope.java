package edu.bjfu.senzhi.backend.module.export.dto;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;

/** 从登录态取身份，具体任务的成员关系由数据库逐次核验。 */
public class FieldScope {
    private final LoginUser user;

    private FieldScope(LoginUser user) { this.user = user; }

    public static FieldScope current() {
        LoginUser user = AuthContext.requireLoginUser();
        if (!user.hasAnyRole(RoleCode.ORG_ADMIN, RoleCode.FIELD_WORKER)) {
            throw new BizException(ErrorCode.FORBIDDEN, "当前角色无法访问野外成果");
        }
        return new FieldScope(user);
    }

    public Long getUserId() { return user.getUserId(); }
    public boolean isGlobal() { return user.isSuperAdmin(); }
    public boolean isManager() { return user.hasRole(RoleCode.ORG_ADMIN); }
    public boolean isWorker() { return user.hasRole(RoleCode.FIELD_WORKER); }
}
