package edu.bjfu.senzhi.backend.module.auth.service;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserMapper;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * “最后超管保护”守卫。
 *
 * <p>“有效超管” = {@code is_deleted = 0 AND status = 1 AND 拥有 SUPER_ADMIN 角色}。
 * 任何会使有效超管数量降为 0 的操作都必须被拒绝（409）。</p>
 *
 * <p><b>必须在事务内调用</b>：{@link #lockActiveSuperAdmins()} 使用
 * {@code SELECT ... FOR UPDATE} 串行化并发降权，避免两个事务各自看到“还有 2 个超管”
 * 而同时降权，最终导致 0 个超管。</p>
 */
@Component
public class SuperAdminGuard {

    private final SysUserMapper userMapper;

    public SuperAdminGuard(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    /**
     * 以排他锁读取当前全部有效超管 ID。
     */
    public List<Long> lockActiveSuperAdmins() {
        List<Long> ids = userMapper.selectActiveSuperAdminIdsForUpdate();
        return ids == null ? Collections.emptyList() : ids;
    }

    /**
     * 目标是否为“最后一个有效超管”。
     */
    public boolean isLastActiveSuperAdmin(List<Long> activeSuperAdminIds, Long targetUserId) {
        return targetUserId != null
                && activeSuperAdminIds != null
                && !activeSuperAdminIds.isEmpty()
                && activeSuperAdminIds.size() <= 1
                && activeSuperAdminIds.contains(targetUserId);
    }

    /**
     * 若操作会移除最后一个有效超管，抛出 409。
     *
     * @param action 中文动作描述，如“停用该账号”
     */
    public void ensureCanRemoveSuperAdmin(List<Long> activeSuperAdminIds, Long targetUserId, String action) {
        if (isLastActiveSuperAdmin(activeSuperAdminIds, targetUserId)) {
            throw new BizException(ErrorCode.CONFLICT, buildMessage(action));
        }
    }

    public static String buildMessage(String action) {
        return "系统至少需要保留一名有效超级管理员，无法" + action;
    }
}
