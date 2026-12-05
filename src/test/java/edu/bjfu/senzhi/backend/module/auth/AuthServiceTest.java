package edu.bjfu.senzhi.backend.module.auth;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.common.util.PasswordUtil;
import edu.bjfu.senzhi.backend.module.auth.dto.ChangePasswordRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.RegisterRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.ResetPasswordRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UpdateProfileRequest;
import edu.bjfu.senzhi.backend.module.auth.entity.SysUser;
import edu.bjfu.senzhi.backend.module.auth.service.impl.AuthServiceImpl;
import edu.bjfu.senzhi.backend.module.auth.service.impl.UserQueryServiceImpl;
import edu.bjfu.senzhi.backend.module.auth.support.AuthStore;
import edu.bjfu.senzhi.backend.module.auth.support.InMemorySysRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.support.InMemorySysUserMapper;
import edu.bjfu.senzhi.backend.module.auth.support.InMemorySysUserRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.vo.CurrentUserVO;
import edu.bjfu.senzhi.backend.module.auth.vo.SecurityQuestionVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {

    private static final long USER_ROLE_ID = 6L;
    private static final long SUPER_ROLE_ID = 1L;
    private static final String RAW_PASSWORD = "Senzhi123";
    private static final String SEED_ANSWER = "北京林业大学";

    private AuthStore store;
    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        store = new AuthStore();
        store.addRole(SUPER_ROLE_ID, "SUPER_ADMIN", "超级管理员", true);
        store.addRole(USER_ROLE_ID, "USER", "注册用户", false);
        InMemorySysUserMapper userMapper = new InMemorySysUserMapper(store);
        InMemorySysRoleMapper roleMapper = new InMemorySysRoleMapper(store);
        InMemorySysUserRoleMapper userRoleMapper = new InMemorySysUserRoleMapper(store);
        service = new AuthServiceImpl(userMapper, roleMapper, userRoleMapper,
                new UserQueryServiceImpl(userMapper, roleMapper));
    }

    private static RegisterRequest registerRequest(String username, String password) {
        RegisterRequest request = new RegisterRequest();
        request.setUsername(username);
        request.setPassword(password);
        request.setRealName("测试用户");
        request.setEmail(username + "@senzhi.edu.cn");
        request.setPhone("13800000000");
        request.setSecurityQuestion("您就读的院校名称是？");
        request.setSecurityAnswer(SEED_ANSWER);
        return request;
    }

    @Test
    void registerCreatesUserWithDefaultRoleAndHashedSecrets() {
        Long userId = service.register(registerRequest("newuser", RAW_PASSWORD));

        SysUser created = store.users.get(userId);
        assertNotNull(created);
        assertTrue(created.getPasswordHash().startsWith("pbkdf2_sha256$"));
        assertFalse(created.getPasswordHash().contains(RAW_PASSWORD), "口令不得明文存储");
        assertTrue(created.getSecurityAnswerHash().startsWith("pbkdf2_sha256$"));
        assertFalse(created.getSecurityAnswerHash().contains(SEED_ANSWER), "密保答案不得明文存储");
        assertEquals(1, store.userRoles.get(userId).size());
        assertTrue(store.userRoles.get(userId).contains(USER_ROLE_ID));
        assertFalse(store.hasSuperAdminRole(userId), "注册不得获得超管角色");
    }

    @Test
    void registerRejectsDuplicateUsername() {
        store.addUser("dupuser", PasswordUtil.hash(RAW_PASSWORD), "已存在");

        BizException ex = assertThrows(BizException.class,
                () -> service.register(registerRequest("dupuser", RAW_PASSWORD)));
        assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        SysUser existing = store.addUser("other", PasswordUtil.hash(RAW_PASSWORD), "他人");
        existing.setEmail("dup@senzhi.edu.cn");
        RegisterRequest request = registerRequest("fresh", RAW_PASSWORD);
        request.setEmail("dup@senzhi.edu.cn");

        BizException ex = assertThrows(BizException.class, () -> service.register(request));
        assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
    }

    @Test
    void registerRejectsWeakPassword() {
        BizException noDigit = assertThrows(BizException.class,
                () -> service.register(registerRequest("weakone", "abcdefgh")));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), noDigit.getCode());

        BizException tooShort = assertThrows(BizException.class,
                () -> service.register(registerRequest("weaktwo", "ab12")));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), tooShort.getCode());
    }

    @Test
    void loginSucceedsAndUpdatesLastLogin() {
        SysUser user = store.addUser("loginuser", PasswordUtil.hash(RAW_PASSWORD), "登录用户");
        store.grant(user.getId(), USER_ROLE_ID);

        LoginUser loginUser = service.login("loginuser", RAW_PASSWORD);

        assertNotNull(loginUser);
        assertEquals(user.getId(), loginUser.getUserId());
        assertTrue(loginUser.hasRole(RoleCode.USER));
        assertNotNull(store.users.get(user.getId()).getLastLoginAt(), "登录成功必须记录最后登录时间");
    }

    @Test
    void loginRejectsWrongPasswordAndUnknownUser() {
        SysUser user = store.addUser("loginuser", PasswordUtil.hash(RAW_PASSWORD), "登录用户");
        store.grant(user.getId(), USER_ROLE_ID);

        BizException wrong = assertThrows(BizException.class,
                () -> service.login("loginuser", "Wrong123"));
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), wrong.getCode(),
                "口令错误必须返回 401");

        BizException unknown = assertThrows(BizException.class,
                () -> service.login("ghost", RAW_PASSWORD));
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), unknown.getCode());
        assertEquals(wrong.getMessage(), unknown.getMessage(), "两种失败提示需一致，避免账号枚举");
    }

    @Test
    void loginRejectsDisabledAccount() {
        SysUser user = store.addUser(11L, "blocked", PasswordUtil.hash(RAW_PASSWORD), "禁用用户", 0, 0);
        store.grant(user.getId(), USER_ROLE_ID);

        BizException ex = assertThrows(BizException.class,
                () -> service.login("blocked", RAW_PASSWORD));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode(), "禁用账号提示 403");
    }

    @Test
    void currentUserExposesRolesButNoSecrets() {
        SysUser user = store.addUser("viuser", PasswordUtil.hash(RAW_PASSWORD), "视图用户");
        store.grant(user.getId(), USER_ROLE_ID);

        CurrentUserVO vo = service.getCurrentUser(user.getId());

        assertEquals("viuser", vo.getUsername());
        assertEquals(1, vo.getRoles().size());
        assertTrue(vo.getRoles().contains("USER"));
        assertFalse(vo.isSuperAdmin());
    }

    @Test
    void updateProfileRejectsEmailTakenByAnotherUser() {
        SysUser me = store.addUser("me", PasswordUtil.hash(RAW_PASSWORD), "我");
        SysUser other = store.addUser("other", PasswordUtil.hash(RAW_PASSWORD), "他人");
        other.setEmail("taken@senzhi.edu.cn");

        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setRealName("我改名了");
        request.setEmail("taken@senzhi.edu.cn");

        BizException ex = assertThrows(BizException.class,
                () -> service.updateProfile(me.getId(), request));
        assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
    }

    @Test
    void updateProfileKeepsSameEmailAllowed() {
        SysUser me = store.addUser("me", PasswordUtil.hash(RAW_PASSWORD), "我");
        me.setEmail("mine@senzhi.edu.cn");

        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setRealName("新名字");
        request.setEmail("mine@senzhi.edu.cn");
        request.setPhone("13900000000");

        CurrentUserVO vo = service.updateProfile(me.getId(), request);

        assertEquals("新名字", vo.getRealName());
        assertEquals("13900000000", vo.getPhone());
    }

    @Test
    void changePasswordValidatesOldAndDifference() {
        SysUser user = store.addUser("pwduser", PasswordUtil.hash(RAW_PASSWORD), "改密用户");
        store.grant(user.getId(), USER_ROLE_ID);

        ChangePasswordRequest wrongOld = new ChangePasswordRequest();
        wrongOld.setOldPassword("Wrong123");
        wrongOld.setNewPassword("NewPass123");
        assertEquals(ErrorCode.BAD_REQUEST.getCode(),
                assertThrows(BizException.class,
                        () -> service.changePassword(user.getId(), wrongOld)).getCode());

        ChangePasswordRequest same = new ChangePasswordRequest();
        same.setOldPassword(RAW_PASSWORD);
        same.setNewPassword(RAW_PASSWORD);
        assertEquals(ErrorCode.BAD_REQUEST.getCode(),
                assertThrows(BizException.class,
                        () -> service.changePassword(user.getId(), same)).getCode());
    }

    @Test
    void changePasswordEnablesLoginWithNewPassword() {
        SysUser user = store.addUser("pwduser", PasswordUtil.hash(RAW_PASSWORD), "改密用户");
        store.grant(user.getId(), USER_ROLE_ID);

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword(RAW_PASSWORD);
        request.setNewPassword("BrandNew123");
        service.changePassword(user.getId(), request);

        assertNotNull(service.login("pwduser", "BrandNew123"));
        assertThrows(BizException.class, () -> service.login("pwduser", RAW_PASSWORD));
    }

    @Test
    void securityQuestionRejectsMissingAndDisabledAccounts() {
        assertEquals(ErrorCode.NOT_FOUND.getCode(),
                assertThrows(BizException.class,
                        () -> service.findSecurityQuestion("ghost")).getCode());

        SysUser disabled = store.addUser(12L, "offuser", PasswordUtil.hash(RAW_PASSWORD), "禁用", 0, 0);
        disabled.setSecurityQuestion("问题");
        assertEquals(ErrorCode.NOT_FOUND.getCode(),
                assertThrows(BizException.class,
                        () -> service.findSecurityQuestion("offuser")).getCode(),
                "禁用账号不得暴露密保问题");
    }

    @Test
    void securityQuestionReturnsExistingQuestion() {
        SysUser user = store.addUser("askuser", PasswordUtil.hash(RAW_PASSWORD), "问答用户");
        user.setSecurityQuestion("您就读的院校名称是？");

        SecurityQuestionVO vo = service.findSecurityQuestion("askuser");

        assertEquals("askuser", vo.getUsername());
        assertEquals("您就读的院校名称是？", vo.getSecurityQuestion());
    }

    @Test
    void resetPasswordRequiresCorrectAnswer() {
        SysUser user = store.addUser("resetuser", PasswordUtil.hash(RAW_PASSWORD), "重置用户");
        user.setSecurityQuestion("您就读的院校名称是？");
        user.setSecurityAnswerHash(PasswordUtil.hash(SEED_ANSWER));

        ResetPasswordRequest wrong = new ResetPasswordRequest();
        wrong.setUsername("resetuser");
        wrong.setSecurityAnswer("北京大学");
        wrong.setNewPassword("ResetPass123");
        assertEquals(ErrorCode.BAD_REQUEST.getCode(),
                assertThrows(BizException.class, () -> service.resetPassword(wrong)).getCode());
    }

    @Test
    void resetPasswordAllowsLoginWithNewPassword() {
        SysUser user = store.addUser("resetuser", PasswordUtil.hash(RAW_PASSWORD), "重置用户");
        user.setSecurityQuestion("您就读的院校名称是？");
        user.setSecurityAnswerHash(PasswordUtil.hash(SEED_ANSWER));
        store.grant(user.getId(), USER_ROLE_ID);

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setUsername("resetuser");
        request.setSecurityAnswer(SEED_ANSWER);
        request.setNewPassword("ResetPass123");
        service.resetPassword(request);

        assertNotNull(service.login("resetuser", "ResetPass123"));
        assertThrows(BizException.class, () -> service.login("resetuser", RAW_PASSWORD));
    }
}
