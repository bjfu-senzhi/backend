package edu.bjfu.senzhi.backend.module.auth;

import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.common.util.PasswordUtil;
import edu.bjfu.senzhi.backend.config.AuthInterceptor;
import edu.bjfu.senzhi.backend.module.auth.controller.AuthController;
import edu.bjfu.senzhi.backend.module.auth.dto.ChangePasswordRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.LoginRequest;
import edu.bjfu.senzhi.backend.module.auth.entity.SysUser;
import edu.bjfu.senzhi.backend.module.auth.service.impl.AuthServiceImpl;
import edu.bjfu.senzhi.backend.module.auth.service.impl.UserQueryServiceImpl;
import edu.bjfu.senzhi.backend.module.auth.support.AuthStore;
import edu.bjfu.senzhi.backend.module.auth.support.InMemorySysRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.support.InMemorySysUserMapper;
import edu.bjfu.senzhi.backend.module.auth.support.InMemorySysUserRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.vo.CurrentUserVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;

import javax.servlet.http.HttpSession;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthControllerTest {

    private static final long USER_ROLE_ID = 6L;
    private static final String RAW_PASSWORD = "Senzhi123";

    private AuthStore store;
    private AuthController controller;
    private SysUser user;

    @BeforeEach
    void setUp() {
        store = new AuthStore();
        store.addRole(USER_ROLE_ID, "USER", "注册用户", false);
        InMemorySysUserMapper userMapper = new InMemorySysUserMapper(store);
        InMemorySysRoleMapper roleMapper = new InMemorySysRoleMapper(store);
        InMemorySysUserRoleMapper userRoleMapper = new InMemorySysUserRoleMapper(store);
        AuthServiceImpl authService = new AuthServiceImpl(userMapper, roleMapper, userRoleMapper,
                new UserQueryServiceImpl(userMapper, roleMapper));
        controller = new AuthController(authService);

        user = store.addUser(9L, "loginuser", PasswordUtil.hash(RAW_PASSWORD), "登录用户", 1, 0);
        user.setEmail("loginuser@senzhi.edu.cn");
        store.grant(user.getId(), USER_ROLE_ID);
    }

    @AfterEach
    void clearContext() {
        AuthContext.clear();
    }

    private static LoginUser sessionUser() {
        return new LoginUser(9L, "loginuser", "登录用户",
                Collections.singleton(RoleCode.USER.getCode()), false, Collections.emptySet());
    }

    @Test
    void loginRotatesSessionToPreventFixation() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession preLoginSession = new MockHttpSession();
        preLoginSession.setAttribute("CART", "kept-out-of-new-session");
        request.setSession(preLoginSession);
        String oldSessionId = preLoginSession.getId();

        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("loginuser");
        loginRequest.setPassword(RAW_PASSWORD);

        Result<CurrentUserVO> result = controller.login(loginRequest, request);

        assertEquals(200, result.getCode());
        assertEquals("loginuser", result.getData().getUsername());
        assertTrue(preLoginSession.isInvalid(), "登录前的会话必须被作废");

        HttpSession newSession = request.getSession(false);
        assertNotNull(newSession);
        assertNotEquals(oldSessionId, newSession.getId(), "登录后会话 ID 必须变化");
        assertNotNull(newSession.getAttribute(AuthInterceptor.SESSION_USER_KEY));
    }

    @Test
    void logoutInvalidatesSession() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthInterceptor.SESSION_USER_KEY, sessionUser());
        request.setSession(session);

        Result<Void> result = controller.logout(request);

        assertEquals(200, result.getCode());
        assertTrue(session.isInvalid(), "登出必须销毁会话");
    }

    @Test
    void changePasswordInvalidatesCurrentSession() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthInterceptor.SESSION_USER_KEY, sessionUser());
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        AuthContext.set(sessionUser());

        ChangePasswordRequest changeRequest = new ChangePasswordRequest();
        changeRequest.setOldPassword(RAW_PASSWORD);
        changeRequest.setNewPassword("Another123");
        Result<Void> result = controller.changePassword(changeRequest, request);

        assertEquals(200, result.getCode());
        assertTrue(session.isInvalid(), "改密后必须要求重新登录");
        assertNull(AuthContext.getCurrentUserIdOrNull());
        assertNotNull(controller.login(loginRequest("Another123"), new MockHttpServletRequest()).getData(),
                "新密码必须可用于登录");
    }

    @Test
    void currentUserReturnsProfileForLoggedInUser() {
        AuthContext.set(sessionUser());

        Result<CurrentUserVO> result = controller.currentUser();

        assertEquals(200, result.getCode());
        assertEquals(9L, result.getData().getId());
        assertEquals(1, result.getData().getRoles().size());
    }

    private static LoginRequest loginRequest(String password) {
        LoginRequest request = new LoginRequest();
        request.setUsername("loginuser");
        request.setPassword(password);
        return request;
    }
}
