package edu.bjfu.senzhi.backend.module.auth;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.common.util.PasswordUtil;
import edu.bjfu.senzhi.backend.module.auth.dto.GrantRolesRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UpdateUserStatusRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UserPageQuery;
import edu.bjfu.senzhi.backend.module.auth.service.SuperAdminGuard;
import edu.bjfu.senzhi.backend.module.auth.service.impl.AdminUserServiceImpl;
import edu.bjfu.senzhi.backend.module.auth.support.AuthStore;
import edu.bjfu.senzhi.backend.module.auth.support.InMemorySysRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.support.InMemorySysUserMapper;
import edu.bjfu.senzhi.backend.module.auth.support.InMemorySysUserRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.vo.AdminUserVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminUserServiceTest {

    private static final long SUPER_ROLE_ID = 1L;
    private static final long SYS_ROLE_ID = 2L;
    private static final long USER_ROLE_ID = 6L;

    private AuthStore store;
    private InMemorySysUserMapper userMapper;
    private AdminUserServiceImpl service;

    @BeforeEach
    void setUp() {
        store = new AuthStore();
        store.addRole(SUPER_ROLE_ID, "SUPER_ADMIN", "超级管理员", true);
        store.addRole(SYS_ROLE_ID, "SYS_ADMIN", "系统管理员", false);
        store.addRole(USER_ROLE_ID, "USER", "注册用户", false);

        userMapper = new InMemorySysUserMapper(store);
        InMemorySysRoleMapper roleMapper = new InMemorySysRoleMapper(store);
        InMemorySysUserRoleMapper userRoleMapper = new InMemorySysUserRoleMapper(store);
        service = new AdminUserServiceImpl(userMapper, roleMapper, userRoleMapper,
                new SuperAdminGuard(userMapper));

        store.addUser(1L, "superadmin", PasswordUtil.hash("Senzhi123"), "超管", 1, 0);
        store.grant(1L, SUPER_ROLE_ID);
        store.addUser(2L, "sysadmin", PasswordUtil.hash("Senzhi123"), "系统管理员", 1, 0);
        store.grant(2L, SYS_ROLE_ID);
        store.addUser(9L, "user_demo", PasswordUtil.hash("Senzhi123"), "普通用户", 1, 0);
        store.grant(9L, USER_ROLE_ID);
    }

    @AfterEach
    void clearContext() {
        AuthContext.clear();
    }

    private static void actAsSuperAdmin() {
        AuthContext.set(new LoginUser(1L, "superadmin", "超管",
                Collections.singleton(RoleCode.SUPER_ADMIN.getCode()), true, Collections.emptySet()));
    }

    private static void actAsSysAdmin() {
        AuthContext.set(new LoginUser(2L, "sysadmin", "系统管理员",
                Collections.singleton(RoleCode.SYS_ADMIN.getCode()), false, Collections.emptySet()));
    }

    private static UpdateUserStatusRequest statusRequest(int status) {
        UpdateUserStatusRequest request = new UpdateUserStatusRequest();
        request.setStatus(status);
        return request;
    }

    private static GrantRolesRequest rolesRequest(Long... roleIds) {
        GrantRolesRequest request = new GrantRolesRequest();
        request.setRoleIds(Arrays.asList(roleIds));
        return request;
    }

    @Test
    void pageReturnsUsersAndFallsBackWhenPageOutOfRange() {
        UserPageQuery query = new UserPageQuery();
        query.setPage(99);
        query.setPageSize(2);

        PageResult<AdminUserVO> result = service.page(query);

        assertEquals(3L, result.getTotal());
        assertEquals(2, result.getPage(), "超出范围的页码应回退到最后一页");
        assertFalse(result.getRecords().isEmpty());
        AdminUserVO first = result.getRecords().get(0);
        assertFalse(first.getRoles().isEmpty(), "列表需带上角色，便于后台展示");
    }

    @Test
    void pageFiltersByRoleCode() {
        UserPageQuery query = new UserPageQuery();
        query.setRoleCode("SUPER_ADMIN");

        PageResult<AdminUserVO> result = service.page(query);

        assertEquals(1L, result.getTotal());
        assertEquals("superadmin", result.getRecords().get(0).getUsername());
    }

    @Test
    void disablingNormalUserSucceeds() {
        actAsSuperAdmin();

        service.updateStatus(9L, statusRequest(0));

        assertEquals(0, store.users.get(9L).getStatus());
    }

    @Test
    void disablingLastSuperAdminIsRejected() {
        actAsSuperAdmin();

        BizException ex = assertThrows(BizException.class,
                () -> service.updateStatus(1L, statusRequest(0)));

        assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("至少需要保留一名有效超级管理员"));
        assertEquals(1, store.users.get(1L).getStatus(), "拒绝后不得修改状态");
    }

    @Test
    void disablingOneOfTwoSuperAdminsIsAllowed() {
        store.addUser(10L, "superadmin2", PasswordUtil.hash("Senzhi123"), "第二超管", 1, 0);
        store.grant(10L, SUPER_ROLE_ID);
        actAsSuperAdmin();

        service.updateStatus(10L, statusRequest(0));

        assertEquals(0, store.users.get(10L).getStatus());
    }

    @Test
    void systemAdminCannotGrantSuperAdminRole() {
        actAsSysAdmin();

        BizException ex = assertThrows(BizException.class,
                () -> service.grantRoles(9L, rolesRequest(SUPER_ROLE_ID, USER_ROLE_ID)));

        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        assertFalse(store.hasSuperAdminRole(9L));
    }

    @Test
    void removingLastSuperAdminRoleIsRejected() {
        actAsSuperAdmin();

        BizException ex = assertThrows(BizException.class,
                () -> service.grantRoles(1L, rolesRequest(USER_ROLE_ID)));

        assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
        assertTrue(store.hasSuperAdminRole(1L), "拒绝后角色不得被移除");
    }

    @Test
    void grantRolesReplacesRolesByDifference() {
        actAsSuperAdmin();

        service.grantRoles(9L, rolesRequest(SUPER_ROLE_ID, USER_ROLE_ID));

        assertTrue(store.hasSuperAdminRole(9L));
        assertTrue(store.userRoles.get(9L).contains(USER_ROLE_ID));

        service.grantRoles(9L, rolesRequest(USER_ROLE_ID));
        assertFalse(store.hasSuperAdminRole(9L), "两个超管时允许移除其一");
    }

    @Test
    void batchDeleteReportsPerItemFailures() {
        actAsSuperAdmin();
        BatchDeleteRequest request = new BatchDeleteRequest();
        request.setIds(Arrays.asList(1L, 999L, 9L));
        request.setReason("课程设计演示清理");

        BatchDeleteResult result = service.batchDelete(request);

        assertEquals(1, result.getSuccessCount());
        assertEquals(2, result.getFailCount());
        List<String> reasons = result.getFailures().stream()
                .map(BatchDeleteResult.FailureItem::getReason)
                .collect(java.util.stream.Collectors.toList());
        assertTrue(reasons.stream().anyMatch(r -> r.contains("当前登录账号")));
        assertTrue(reasons.stream().anyMatch(r -> r.contains("用户不存在或已删除")));
        assertEquals(1, store.users.get(9L).getIsDeleted(), "普通用户应被逻辑删除");
        assertEquals(0, store.users.get(1L).getIsDeleted(), "超管不得被删除");
    }

    @Test
    void batchDeleteCannotEmptyAllSuperAdminsInOneRequest() {
        store.addUser(10L, "superadmin2", PasswordUtil.hash("Senzhi123"), "第二超管", 1, 0);
        store.grant(10L, SUPER_ROLE_ID);
        actAsSuperAdmin();
        BatchDeleteRequest request = new BatchDeleteRequest();
        request.setIds(Arrays.asList(10L, 1L));

        BatchDeleteResult result = service.batchDelete(request);

        assertEquals(1, result.getSuccessCount());
        assertEquals(1, result.getFailCount());
        long remaining = store.users.values().stream()
                .filter(u -> u.getIsDeleted() == 0 && u.getStatus() == 1)
                .filter(u -> store.hasSuperAdminRole(u.getId()))
                .count();
        assertEquals(1L, remaining, "批量删除后必须仍保留一名有效超管");
    }

    @Test
    void listRolesReturnsDictionary() {
        List<?> roles = service.listRoles();

        assertEquals(3, roles.size());
    }

    @Test
    void detailIncludesRoles() {
        AdminUserVO detail = service.getDetail(1L);

        assertEquals("superadmin", detail.getUsername());
        assertEquals(1, detail.getRoles().size());
        assertEquals("SUPER_ADMIN", detail.getRoles().get(0).getRoleCode());
    }

    @Test
    void grantRolesRejectsUnknownRoleId() {
        actAsSuperAdmin();

        BizException ex = assertThrows(BizException.class,
                () -> service.grantRoles(9L, rolesRequest(999L)));

        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
        assertTrue(new HashSet<>(store.userRoles.get(9L)).contains(USER_ROLE_ID),
                "非法请求不得改变现有角色");
    }
}
