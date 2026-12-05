package edu.bjfu.senzhi.backend.config;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.*;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.lang.reflect.Method;

public class AuthInterceptor implements HandlerInterceptor {
    public static final String SESSION_USER_KEY = "LOGIN_USER";
    private static final String SUPER_ADMIN_ROLE = "SUPER_ADMIN";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        HttpSession session = request.getSession(false);
        LoginUser loginUser = null;
        if (session != null) {
            Object obj = session.getAttribute(SESSION_USER_KEY);
            if (obj instanceof LoginUser) {
                loginUser = (LoginUser) obj;
                loginUser = refreshUserStatus(loginUser, session);
            }
        }

        HandlerMethod handlerMethod = (HandlerMethod) handler;
        Method method = handlerMethod.getMethod();
        Class<?> controllerClass = handlerMethod.getBeanType();

        RequireRoles requireRoles = method.getAnnotation(RequireRoles.class);
        if (requireRoles == null) {
            requireRoles = controllerClass.getAnnotation(RequireRoles.class);
        }

        RequireLogin requireLogin = method.getAnnotation(RequireLogin.class);
        if (requireLogin == null) {
            requireLogin = controllerClass.getAnnotation(RequireLogin.class);
        }

        if ((requireLogin != null || requireRoles != null) && loginUser == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        if (requireRoles != null) {
            checkRoles(loginUser, requireRoles.value());
        }

        if (loginUser != null) {
            AuthContext.set(loginUser);
        }

        return true;
    }

    private void checkRoles(LoginUser loginUser, RoleCode[] value) {
        if (loginUser.isSuperAdmin()) {
            return;
        }

        if (!loginUser.hasAnyRole(value)) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
    }

    protected LoginUser refreshUserStatus(LoginUser user, HttpSession session) {
        // 默认直接返回 Session 中的用户信息
        return user;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 务必清理 ThreadLocal，防止线程池复用导致的线程污染与内存泄漏
        AuthContext.clear();
    }
}
