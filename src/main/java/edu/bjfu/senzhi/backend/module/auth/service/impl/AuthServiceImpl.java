package edu.bjfu.senzhi.backend.module.auth.service.impl;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.common.util.PasswordUtil;
import edu.bjfu.senzhi.backend.module.auth.dto.ChangePasswordRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.RegisterRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.ResetPasswordRequest;
import edu.bjfu.senzhi.backend.module.auth.dto.UpdateProfileRequest;
import edu.bjfu.senzhi.backend.module.auth.entity.SysRole;
import edu.bjfu.senzhi.backend.module.auth.entity.SysUser;
import edu.bjfu.senzhi.backend.module.auth.enums.UserStatus;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserMapper;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.service.AuthService;
import edu.bjfu.senzhi.backend.module.auth.service.UserQueryService;
import edu.bjfu.senzhi.backend.module.auth.vo.CurrentUserVO;
import edu.bjfu.senzhi.backend.module.auth.vo.SecurityQuestionVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * {@link AuthService} 实现。
 *
 * <p>注册仅授予 USER 角色，任何请求参数都无法获得 SUPER_ADMIN / SYS_ADMIN。</p>
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private static final String DEFAULT_ROLE_CODE = "USER";
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final UserQueryService userQueryService;

    public AuthServiceImpl(SysUserMapper userMapper,
                           SysRoleMapper roleMapper,
                           SysUserRoleMapper userRoleMapper,
                           UserQueryService userQueryService) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.userQueryService = userQueryService;
    }

    @Override
    @Transactional
    public Long register(RegisterRequest request) {
        String username = trimToNull(request.getUsername());
        String email = trimToNull(request.getEmail());
        if (username == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户名不能为空");
        }
        if (userMapper.selectByUsername(username) != null) {
            throw new BizException(ErrorCode.CONFLICT, "用户名已被占用");
        }
        if (email != null) {
            SysUser existing = userMapper.selectByEmail(email);
            if (existing != null) {
                throw new BizException(ErrorCode.CONFLICT, "邮箱已被注册");
            }
        }
        assertPasswordPolicy(request.getPassword());

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(PasswordUtil.hash(request.getPassword()));
        user.setRealName(trimToNull(request.getRealName()));
        user.setEmail(email);
        user.setPhone(trimToNull(request.getPhone()));
        String question = trimToNull(request.getSecurityQuestion());
        String answer = trimToNull(request.getSecurityAnswer());
        user.setSecurityQuestion(question);
        user.setSecurityAnswerHash(answer == null ? null : PasswordUtil.hash(answer));
        user.setStatus(UserStatus.ENABLED.getCode());
        user.setIsDeleted(0);
        userMapper.insert(user);

        SysRole defaultRole = roleMapper.selectByCode(DEFAULT_ROLE_CODE);
        if (defaultRole == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "系统缺少默认角色 USER，无法完成注册");
        }
        userRoleMapper.insertBatch(user.getId(),
                Collections.singletonList(defaultRole.getId()), user.getId());

        log.info("新用户注册成功: username={}, userId={}", username, user.getId());
        return user.getId();
    }

    @Override
    public LoginUser login(String username, String password) {
        String account = trimToNull(username);
        SysUser user = account == null ? null : userMapper.selectByUsername(account);
        // 账号不存在与口令错误返回同一提示，避免账号枚举
        if (user == null || !PasswordUtil.verify(password, user.getPasswordHash())) {
            log.warn("登录失败: username={}", account);
            throw new BizException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != UserStatus.ENABLED.getCode()) {
            log.warn("禁用账号尝试登录: username={}", account);
            throw new BizException(ErrorCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }

        userMapper.touchLastLoginAt(user.getId(), LocalDateTime.now());
        LoginUser loginUser = userQueryService.getLoginUser(user.getId());
        if (loginUser == null) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号状态异常，请联系管理员");
        }
        return loginUser;
    }

    @Override
    public CurrentUserVO getCurrentUser(Long userId) {
        SysUser user = requireUser(userId);
        List<SysRole> roles = roleMapper.selectByUserId(userId);
        CurrentUserVO vo = new CurrentUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setAvatarFileId(user.getAvatarFileId());
        vo.setStatus(user.getStatus());
        vo.setLastLoginAt(user.getLastLoginAt());
        vo.setRoles(roles == null ? Collections.emptyList()
                : roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList()));
        vo.setSuperAdmin(roles != null && roles.stream().anyMatch(SysRole::isSuperAdminRole));
        return vo;
    }

    @Override
    public CurrentUserVO updateProfile(Long userId, UpdateProfileRequest request) {
        SysUser user = requireUser(userId);
        String email = trimToNull(request.getEmail());
        if (email != null && !email.equals(user.getEmail())) {
            SysUser existing = userMapper.selectByEmail(email);
            if (existing != null && !existing.getId().equals(userId)) {
                throw new BizException(ErrorCode.CONFLICT, "邮箱已被其他账号使用");
            }
        }
        user.setRealName(trimToNull(request.getRealName()));
        user.setEmail(email);
        user.setPhone(trimToNull(request.getPhone()));
        user.setAvatarFileId(request.getAvatarFileId());
        userMapper.updateProfile(user);
        return getCurrentUser(userId);
    }

    @Override
    public void changePassword(Long userId, ChangePasswordRequest request) {
        SysUser user = requireUser(userId);
        if (!PasswordUtil.verify(request.getOldPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "原密码不正确");
        }
        assertPasswordPolicy(request.getNewPassword());
        if (PasswordUtil.verify(request.getNewPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "新密码不能与原密码相同");
        }
        userMapper.updatePassword(userId, PasswordUtil.hash(request.getNewPassword()));
        log.info("用户修改密码成功: userId={}", userId);
    }

    @Override
    public SecurityQuestionVO findSecurityQuestion(String username) {
        String account = trimToNull(username);
        SysUser user = account == null ? null : userMapper.selectByUsername(account);
        // 账号不存在或已禁用统一返回 404，避免泄露账号状态
        if (user == null || user.getStatus() == null
                || user.getStatus() != UserStatus.ENABLED.getCode()) {
            throw new BizException(ErrorCode.NOT_FOUND, "账号不存在或不可用");
        }
        if (trimToNull(user.getSecurityQuestion()) == null) {
            throw new BizException(ErrorCode.CONFLICT, "该账号未设置密保问题，请联系管理员重置");
        }
        return new SecurityQuestionVO(user.getUsername(), user.getSecurityQuestion());
    }

    @Override
    public void resetPassword(ResetPasswordRequest request) {
        String account = trimToNull(request.getUsername());
        SysUser user = account == null ? null : userMapper.selectByUsername(account);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "账号不存在");
        }
        if (user.getStatus() == null || user.getStatus() != UserStatus.ENABLED.getCode()) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }
        String answerHash = user.getSecurityAnswerHash();
        if (trimToNull(answerHash) == null) {
            throw new BizException(ErrorCode.CONFLICT, "该账号未设置密保问题，请联系管理员重置");
        }
        if (!PasswordUtil.verify(trimToNull(request.getSecurityAnswer()), answerHash)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "密保答案不正确");
        }
        assertPasswordPolicy(request.getNewPassword());
        userMapper.updatePassword(user.getId(), PasswordUtil.hash(request.getNewPassword()));
        log.info("用户通过密保重置密码成功: userId={}", user.getId());
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userId == null ? null : userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在或已被删除");
        }
        return user;
    }

    private static void assertPasswordPolicy(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new BizException(ErrorCode.BAD_REQUEST,
                    "密码长度不能少于 " + MIN_PASSWORD_LENGTH + " 位");
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char c : password.toCharArray()) {
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        if (!hasLetter || !hasDigit) {
            throw new BizException(ErrorCode.BAD_REQUEST, "密码必须同时包含字母与数字");
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
