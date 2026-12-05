package edu.bjfu.senzhi.backend.module.auth.service;

import edu.bjfu.senzhi.backend.common.security.LoginUser;

import java.util.Set;

/**
 * 账号与角色的只读查询服务（M1 对外协作接口）。
 *
 * <p>跨模块需要登录态信息时只能依赖本接口或 {@code AuthContext}，
 * 禁止直接注入 auth 模块的 Mapper。</p>
 */
public interface UserQueryService {

    /**
     * 构造登录态。
     *
     * @return 账号不存在、已逻辑删除或已禁用时返回 {@code null}
     */
    LoginUser getLoginUser(Long userId);

    Set<String> findRoleCodes(Long userId);

    boolean isEnabledUser(Long userId);

    /**
     * 是否为“有效超管”：未删除、已启用且拥有超级管理员角色。
     */
    boolean isActiveSuperAdmin(Long userId);
}
