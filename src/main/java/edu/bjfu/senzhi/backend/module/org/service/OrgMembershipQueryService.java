package edu.bjfu.senzhi.backend.module.org.service;

import java.util.Set;

/**
 * M7 对外提供的单位成员关系只读服务。
 *
 * <p>M1 构造登录态、M8 等模块判断单位数据范围时可依赖本接口，
 * 不应直接注入 M7 的 Mapper。</p>
 */
public interface OrgMembershipQueryService {
    Set<Long> findActiveOrgIds(Long userId);

    Set<Long> findActiveManagedOrgIds(Long userId);

    boolean isActiveMember(Long orgId, Long userId);
}
