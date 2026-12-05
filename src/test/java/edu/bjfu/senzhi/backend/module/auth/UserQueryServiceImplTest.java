package edu.bjfu.senzhi.backend.module.auth;

import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.auth.service.impl.UserQueryServiceImpl;
import edu.bjfu.senzhi.backend.module.auth.support.AuthStore;
import edu.bjfu.senzhi.backend.module.auth.support.InMemorySysRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.support.InMemorySysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserQueryServiceImplTest {

    private static final long USER_ROLE_ID = 6L;
    private static final long SUPER_ROLE_ID = 1L;
    private static final long EXPERT_ROLE_ID = 5L;

    private AuthStore store;
    private UserQueryServiceImpl service;

    @BeforeEach
    void setUp() {
        store = new AuthStore();
        store.addRole(SUPER_ROLE_ID, "SUPER_ADMIN", "超级管理员", true);
        store.addRole(EXPERT_ROLE_ID, "EXPERT", "认证专家", false);
        store.addRole(USER_ROLE_ID, "USER", "注册用户", false);
        service = new UserQueryServiceImpl(
                new InMemorySysUserMapper(store), new InMemorySysRoleMapper(store));
    }

    @Test
    void buildsLoginUserWithRoles() {
        store.addUser(9L, "user_demo", "hash", "林小知", 1, 0);
        store.grant(9L, USER_ROLE_ID);

        LoginUser loginUser = service.getLoginUser(9L);

        assertNotNull(loginUser);
        assertEquals(9L, loginUser.getUserId());
        assertEquals("user_demo", loginUser.getUsername());
        assertEquals("林小知", loginUser.getRealName());
        assertTrue(loginUser.hasRole(RoleCode.USER));
        assertFalse(loginUser.isSuperAdmin(), "普通注册用户不得具备超管标志");
        assertTrue(loginUser.getOrgIds().isEmpty(), "orgIds 依赖 M7，本期必须为空集合");
    }

    @Test
    void superAdminRoleSetsFlag() {
        store.addUser(1L, "superadmin", "hash", "张林（超管）", 1, 0);
        store.grant(1L, SUPER_ROLE_ID);

        LoginUser loginUser = service.getLoginUser(1L);

        assertNotNull(loginUser);
        assertTrue(loginUser.isSuperAdmin());
        assertTrue(loginUser.hasRole(RoleCode.SUPER_ADMIN));
    }

    @Test
    void credentialStampTracksPasswordHash() {
        edu.bjfu.senzhi.backend.module.auth.entity.SysUser user =
                store.addUser(9L, "stamp_user", "hash-one", "用户", 1, 0);

        String before = service.getLoginUser(9L).getCredentialStamp();
        assertNotNull(before);

        user.setPasswordHash("hash-two");
        String after = service.getLoginUser(9L).getCredentialStamp();

        assertNotNull(after);
        assertFalse(before.equals(after), "口令变更后指纹必须变化，旧会话才能被识别并失效");
    }

    @Test
    void disabledDeletedOrMissingUserYieldsNull() {
        store.addUser(3L, "disabled_user", "hash", "禁用用户", 0, 0);
        store.addUser(4L, "deleted_user", "hash", "已删用户", 1, 1);

        assertNull(service.getLoginUser(3L), "禁用账号不得生成登录态");
        assertNull(service.getLoginUser(4L), "逻辑删除账号不得生成登录态");
        assertNull(service.getLoginUser(999L));
        assertNull(service.getLoginUser(null));
    }

    @Test
    void findRoleCodesReturnsAllAssignedRoles() {
        store.addUser(7L, "expert_botany", "hash", "刘银杏", 1, 0);
        store.grant(7L, EXPERT_ROLE_ID);
        store.grant(7L, USER_ROLE_ID);

        assertEquals(2, service.findRoleCodes(7L).size());
        assertTrue(service.findRoleCodes(7L).contains("EXPERT"));
        assertTrue(service.findRoleCodes(999L).isEmpty());
    }

    @Test
    void isEnabledUserReflectsStatusAndDeletion() {
        store.addUser(1L, "ok", "hash", "正常", 1, 0);
        store.addUser(2L, "off", "hash", "禁用", 0, 0);
        store.addUser(3L, "gone", "hash", "删除", 1, 1);

        assertTrue(service.isEnabledUser(1L));
        assertFalse(service.isEnabledUser(2L));
        assertFalse(service.isEnabledUser(3L));
        assertFalse(service.isEnabledUser(null));
    }

    @Test
    void isActiveSuperAdminRequiresEnabledSuperAdmin() {
        store.addUser(1L, "superadmin", "hash", "超管", 1, 0);
        store.grant(1L, SUPER_ROLE_ID);
        store.addUser(2L, "superadmin_off", "hash", "禁用超管", 0, 0);
        store.grant(2L, SUPER_ROLE_ID);
        store.addUser(3L, "orgadmin", "hash", "单位管理者", 1, 0);
        store.grant(3L, USER_ROLE_ID);

        assertTrue(service.isActiveSuperAdmin(1L));
        assertFalse(service.isActiveSuperAdmin(2L), "被禁用的超管不计入有效超管");
        assertFalse(service.isActiveSuperAdmin(3L));
    }
}
