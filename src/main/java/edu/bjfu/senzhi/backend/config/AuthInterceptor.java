package edu.bjfu.senzhi.backend.config;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.*;
import edu.bjfu.senzhi.backend.module.auth.service.UserQueryService;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.lang.reflect.Method;

public class AuthInterceptor implements HandlerInterceptor {
    public static final String SESSION_USER_KEY = "LOGIN_USER";

    private UserQueryService userQueryService;

    /**
     * 由 spring-mvc.xml 注入；允许为空以兼容纯单元测试场景。
     */
    public void setUserQueryService(UserQueryService userQueryService) {
        this.userQueryService = userQueryService;
    }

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
            // 已登录但角色不足属于"无权限"，必须返回 403（401 仅用于未登录）
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    protected LoginUser refreshUserStatus(LoginUser user, HttpSession session) {
        if (userQueryService == null) {
            // 未装配查询服务时退化为信任会话内容（仅用于单测/演练）
            return user;
        }
        LoginUser fresh = userQueryService.getLoginUser(user.getUserId());
        if (fresh == null) {
            // 账号被禁用/逻辑删除/已不存在：立即作废会话中的登录态，后续请求按未登录处理
            session.removeAttribute(SESSION_USER_KEY);
            return null;
        }
        String currentStamp = user.getCredentialStamp();
        if (currentStamp != null && !currentStamp.equals(fresh.getCredentialStamp())) {
            // 口令已变更（自助改密或密保重置）：作废旧会话，强制重新登录
            session.removeAttribute(SESSION_USER_KEY);
            return null;
        }
        // 角色或姓名等可能已变更，用最新登录态覆盖会话
        session.setAttribute(SESSION_USER_KEY, fresh);
        return fresh;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 务必清理 ThreadLocal，防止线程池复用导致的线程污染与内存泄漏
        AuthContext.clear();
    }
}
