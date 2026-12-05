package edu.bjfu.senzhi.backend.module.auth.service;

import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.module.auth.dto.ChangePasswordRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.RegisterRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.ResetPasswordRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UpdateProfileRequest;
import edu.bjfu.senzhi.backend.module.auth.vo.CurrentUserVO;
import edu.bjfu.senzhi.backend.module.auth.vo.SecurityQuestionVO;

/**
 * 自助账号服务：注册、登录校验、资料与口令维护。
 *
 * <p>本接口不感知 {@code HttpSession}，会话的创建/销毁由 Web 层负责，
 * 便于在无容器环境下进行单元测试。</p>
 */
public interface AuthService {

    /**
     * 注册普通用户（默认授予 USER 角色）。
     *
     * @return 新用户 ID
     */
    Long register(RegisterRequest request);

    /**
     * 校验账号口令。
     *
     * @throws edu.bjfu.senzhi.backend.common.exception.BizException 口令错误返回 401，
     *                                                              账号禁用返回 403
     */
    LoginUser login(String username, String password);

    CurrentUserVO getCurrentUser(Long userId);

    CurrentUserVO updateProfile(Long userId, UpdateProfileRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);

    SecurityQuestionVO findSecurityQuestion(String username);

    void resetPassword(ResetPasswordRequest request);
}
