package edu.bjfu.senzhi.backend.module.org.service.impl;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessScope;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessService;
import edu.bjfu.senzhi.backend.module.org.service.OrgMembershipQueryService;
import org.springframework.stereotype.Service;

/** 根据系统角色与 M7 成员关系计算数据范围。 */
@Service
public class OrgAccessServiceImpl implements OrgAccessService {
    private final OrgMembershipQueryService membershipQueryService;

    public OrgAccessServiceImpl(OrgMembershipQueryService membershipQueryService) {
        this.membershipQueryService = membershipQueryService;
    }

    @Override
    public OrgAccessScope resolve(LoginUser user) {
        if (user == null || user.getUserId() == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return new OrgAccessScope(
                user.getUserId(),
                user.isSuperAdmin() || user.hasRole(RoleCode.SYS_ADMIN),
                user.hasRole(RoleCode.ORG_ADMIN),
                user.hasRole(RoleCode.FIELD_WORKER),
                membershipQueryService.findActiveOrgIds(user.getUserId()),
                membershipQueryService.findActiveManagedOrgIds(user.getUserId())
        );
    }

    @Override
    public OrgAccessScope requireCurrent() {
        return resolve(AuthContext.requireLoginUser());
    }
}
