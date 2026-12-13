package edu.bjfu.senzhi.backend.module.audit.service;
import edu.bjfu.senzhi.backend.common.security.RoleCode;

/** 跨模块公共服务：在已通过业务权限检查的事务中调用。 */
public interface BizHistoryService {
    void record(String bizType, Long bizId, String oldStatus, String newStatus,
                RoleCode actingRole, Long sourceOrgId, Long targetOrgId, HistoryReason reason);
}
