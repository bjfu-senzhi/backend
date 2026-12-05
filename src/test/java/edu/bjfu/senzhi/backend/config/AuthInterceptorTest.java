package edu.bjfu.senzhi.backend.config;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.common.security.RequireRoles;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.auth.service.UserQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthInterceptorTest {

    private final AuthInterceptor interceptor = new AuthInterceptor();

    @AfterEach
    void clearContext() {
        AuthContext.clear();
    }

    @SuppressWarnings("unused")
    static class SecuredController {
        @RequireRoles(RoleCode.SUPER_ADMIN)
        public void superAdminOnly() {
        }

        @RequireLogin
        public void loginOnly() {
        }

        @RequireRoles({RoleCode.EXPERT, RoleCode.SYS_ADMIN})
        public void expertOrSysAdmin() {
        }

        public void open() {
        }
    }

    private static HandlerMethod handlerFor(String methodName) throws NoSuchMethodException {
        Method method = SecuredController.class.getMethod(methodName);
        return new HandlerMethod(new SecuredController(), method);
    }

    private static MockHttpServletRequest requestWith(LoginUser loginUser) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (loginUser != null) {
            MockHttpSession session = new MockHttpSession();
            session.setAttribute(AuthInterceptor.SESSION_USER_KEY, loginUser);
            request.setSession(session);
        }
        return request;
    }

    private static LoginUser userWith(RoleCode... roleCodes) {
        java.util.Set<String> codes = new java.util.HashSet<>();
        for (RoleCode roleCode : roleCodes) {
            codes.add(roleCode.getCode());
        }
        return new LoginUser(9L, "user_demo", "林小知", codes, false, Collections.emptySet());
    }

    @Test
    void authenticatedUserWithoutRequiredRoleIsForbidden() throws Exception {
        MockHttpServletRequest request = requestWith(userWith(RoleCode.USER));

        BizException ex = assertThrows(BizException.class, () -> interceptor.preHandle(
                request, new MockHttpServletResponse(), handlerFor("superAdminOnly")));

        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode(),
                "已登录但角色不足时必须返回 403，而不是 401");
    }

    @Test
    void unauthenticatedRequestToSecuredEndpointIsUnauthorized() throws Exception {
        MockHttpServletRequest request = requestWith(null);

        BizException ex = assertThrows(BizException.class, () -> interceptor.preHandle(
                request, new MockHttpServletResponse(), handlerFor("loginOnly")));

        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
    }

    @Test
    void superAdminBypassesRoleCheck() throws Exception {
        LoginUser superAdmin = new LoginUser(1L, "superadmin", "张林（超管）",
                Collections.singleton(RoleCode.SUPER_ADMIN.getCode()), true, Collections.emptySet());

        assertDoesNotThrow(() -> interceptor.preHandle(
                requestWith(superAdmin), new MockHttpServletResponse(), handlerFor("superAdminOnly")));
    }

    @Test
    void anyRequiredRoleIsEnough() throws Exception {
        assertDoesNotThrow(() -> interceptor.preHandle(
                requestWith(userWith(RoleCode.EXPERT)), new MockHttpServletResponse(),
                handlerFor("expertOrSysAdmin")));
        assertDoesNotThrow(() -> interceptor.preHandle(
                requestWith(userWith(RoleCode.SYS_ADMIN)), new MockHttpServletResponse(),
                handlerFor("expertOrSysAdmin")));
    }

    @Test
    void unrelatedRoleOnAnyOfRequiredRolesIsForbidden() throws Exception {
        BizException ex = assertThrows(BizException.class, () -> interceptor.preHandle(
                requestWith(userWith(RoleCode.USER)), new MockHttpServletResponse(),
                handlerFor("expertOrSysAdmin")));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void openEndpointPassesWithoutSession() throws Exception {
        MockHttpServletRequest request = requestWith(null);

        boolean allowed = interceptor.preHandle(request, new MockHttpServletResponse(), handlerFor("open"));

        assertTrue(allowed);
    }

    @Test
    void authenticatedLoginUserIsPublishedToAuthContext() throws Exception {
        MockHttpServletRequest request = requestWith(userWith(RoleCode.USER));

        interceptor.preHandle(request, new MockHttpServletResponse(), handlerFor("open"));

        assertEquals(9L, AuthContext.getCurrentUserId());
    }

    @Test
    void logoutClearsAuthContext() {
        AuthContext.set(userWith(RoleCode.USER));
        AuthContext.clear();
        assertEquals(null, AuthContext.getCurrentUserIdOrNull());
    }

    /** 用固定返回值替代数据库查询的桩。 */
    private static UserQueryService stubUserQuery(LoginUser freshLoginUser) {
        return new UserQueryService() {
            @Override
            public LoginUser getLoginUser(Long userId) {
                return freshLoginUser;
            }

            @Override
            public Set<String> findRoleCodes(Long userId) {
                return freshLoginUser == null
                        ? Collections.emptySet()
                        : freshLoginUser.getRoles();
            }

            @Override
            public boolean isEnabledUser(Long userId) {
                return freshLoginUser != null;
            }

            @Override
            public boolean isActiveSuperAdmin(Long userId) {
                return freshLoginUser != null && freshLoginUser.isSuperAdmin();
            }
        };
    }

    @Test
    void disabledAccountInvalidatesExistingSession() throws Exception {
        AuthInterceptor wired = new AuthInterceptor();
        wired.setUserQueryService(stubUserQuery(null));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthInterceptor.SESSION_USER_KEY, userWith(RoleCode.USER));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);

        BizException ex = assertThrows(BizException.class, () -> wired.preHandle(
                request, new MockHttpServletResponse(), handlerFor("loginOnly")));

        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex.getCode(),
                "账号被禁用/删除后，旧会话必须按未登录处理");
        assertNull(session.getAttribute(AuthInterceptor.SESSION_USER_KEY),
                "失效登录态必须从会话中移除");
    }

    @Test
    void passwordChangeInvalidatesExistingSession() throws Exception {
        LoginUser stale = new LoginUser(9L, "user_demo", "林小知",
                Collections.singleton(RoleCode.USER.getCode()), false, Collections.emptySet(), "old-stamp");
        LoginUser fresh = new LoginUser(9L, "user_demo", "林小知",
                Collections.singleton(RoleCode.USER.getCode()), false, Collections.emptySet(), "new-stamp");

        AuthInterceptor wired = new AuthInterceptor();
        wired.setUserQueryService(stubUserQuery(fresh));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthInterceptor.SESSION_USER_KEY, stale);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);

        BizException ex = assertThrows(BizException.class, () -> wired.preHandle(
                request, new MockHttpServletResponse(), handlerFor("loginOnly")));

        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex.getCode(),
                "口令变更后旧会话必须失效并要求重新登录");
        assertNull(session.getAttribute(AuthInterceptor.SESSION_USER_KEY));
    }

    @Test
    void refreshedRolesReplaceStaleSessionRoles() throws Exception {
        Set<String> expertRoles = new HashSet<>();
        expertRoles.add(RoleCode.EXPERT.getCode());
        LoginUser refreshed = new LoginUser(9L, "user_demo", "林小知", expertRoles, false,
                Collections.emptySet());

        AuthInterceptor wired = new AuthInterceptor();
        wired.setUserQueryService(stubUserQuery(refreshed));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthInterceptor.SESSION_USER_KEY, userWith(RoleCode.USER));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);

        assertDoesNotThrow(() -> wired.preHandle(
                request, new MockHttpServletResponse(), handlerFor("expertOrSysAdmin")));

        LoginUser sessionUser = (LoginUser) session.getAttribute(AuthInterceptor.SESSION_USER_KEY);
        assertNotNull(sessionUser);
        assertTrue(sessionUser.hasRole(RoleCode.EXPERT),
                "角色变更后会话应被刷新为最新角色，而不是继续沿用旧快照");
    }
}
