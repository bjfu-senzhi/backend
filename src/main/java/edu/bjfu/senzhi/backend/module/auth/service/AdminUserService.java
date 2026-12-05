package edu.bjfu.senzhi.backend.module.auth.service;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.auth.dto.GrantRolesRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UpdateUserStatusRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UserPageQuery;
import edu.bjfu.senzhi.backend.module.auth.vo.AdminUserVO;
import edu.bjfu.senzhi.backend.module.auth.vo.RoleVO;

import java.util.List;

/**
 * 后台账号管理服务（SUPER_ADMIN / SYS_ADMIN）。
 */
public interface AdminUserService {

    PageResult<AdminUserVO> page(UserPageQuery query);

    AdminUserVO getDetail(Long userId);

    void updateStatus(Long userId, UpdateUserStatusRequest request);

    /**
     * 覆盖式角色授权，并对 SUPER_ADMIN 角色施加额外限制。
     */
    void grantRoles(Long userId, GrantRolesRequest request);

    BatchDeleteResult batchDelete(BatchDeleteRequest request);

    List<RoleVO> listRoles();
}
