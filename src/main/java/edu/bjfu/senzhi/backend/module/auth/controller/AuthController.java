package edu.bjfu.senzhi.backend.module.auth.controller;

import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.config.AuthInterceptor;
import edu.bjfu.senzhi.backend.module.auth.dto.ChangePasswordRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.LoginRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.RegisterRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.ResetPasswordRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UpdateProfileRequest;
import edu.bjfu.senzhi.backend.module.auth.service.AuthService;
import edu.bjfu.senzhi.backend.module.auth.vo.CurrentUserVO;
import edu.bjfu.senzhi.backend.module.auth.vo.SecurityQuestionVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;

/**
 * 自助账号接口（/api/auth/**）。
 *
 * <p>会话生命周期由本层负责：登录时先作废旧会话再新建（防会话固定），
 * 登出与改密后立即销毁会话。</p>
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String LOGOUT_MESSAGE = "已退出登录";
    private static final String PASSWORD_CHANGED_MESSAGE = "密码已更新，请重新登录";

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public Result<Long> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok("注册成功", authService.register(request));
    }

    @PostMapping("/login")
    public Result<CurrentUserVO> login(@Valid @RequestBody LoginRequest request,
                                       HttpServletRequest httpRequest) {
        LoginUser loginUser = authService.login(request.getUsername(), request.getPassword());

        // 防会话固定：先作废既有会话，再创建新会话写入登录态
        HttpSession existing = httpRequest.getSession(false);
        if (existing != null) {
            existing.invalidate();
        }
        HttpSession session = httpRequest.getSession(true);
        session.setAttribute(AuthInterceptor.SESSION_USER_KEY, loginUser);

        return Result.ok("登录成功", authService.getCurrentUser(loginUser.getUserId()));
    }

    @PostMapping("/logout")
    @RequireLogin
    public Result<Void> logout(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        AuthContext.clear();
        return Result.ok(LOGOUT_MESSAGE, null);
    }

    @GetMapping("/me")
    @RequireLogin
    public Result<CurrentUserVO> currentUser() {
        return Result.ok(authService.getCurrentUser(AuthContext.getCurrentUserId()));
    }

    @PutMapping("/me")
    @RequireLogin
    public Result<CurrentUserVO> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return Result.ok("资料已更新",
                authService.updateProfile(AuthContext.getCurrentUserId(), request));
    }

    @PutMapping("/password")
    @RequireLogin
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                       HttpServletRequest httpRequest) {
        authService.changePassword(AuthContext.getCurrentUserId(), request);
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        AuthContext.clear();
        return Result.ok(PASSWORD_CHANGED_MESSAGE, null);
    }

    @GetMapping("/security-question")
    public Result<SecurityQuestionVO> securityQuestion(@RequestParam("username") String username) {
        return Result.ok(authService.findSecurityQuestion(username));
    }

    @PostMapping("/password/reset")
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return Result.ok("密码已重置，请使用新密码登录", null);
    }
}
