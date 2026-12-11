package edu.bjfu.senzhi.backend.module.audit.service.impl;
import edu.bjfu.senzhi.backend.module.audit.entity.BizHistory;
import edu.bjfu.senzhi.backend.module.audit.mapper.BizHistoryMapper;
import edu.bjfu.senzhi.backend.module.audit.service.BizHistoryService;
import edu.bjfu.senzhi.backend.module.audit.service.HistoryReason;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BizHistoryServiceImpl implements BizHistoryService {
    private final BizHistoryMapper mapper;
    public BizHistoryServiceImpl(BizHistoryMapper mapper) {
        this.mapper = mapper;
    }

    // 与原业务修改使用同一事务；如果原业务回滚，状态历史也回滚。
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String bizType, Long bizId, String oldStatus, String newStatus,
                       RoleCode actingRole, Long sourceOrgId, Long targetOrgId, HistoryReason reason) {
        LoginUser user = AuthContext.requireLoginUser();
        if (actingRole == null || (!user.getRoles().contains(actingRole.getCode())
                && !(user.isSuperAdmin() && actingRole == RoleCode.SUPER_ADMIN))) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        // 只接受业务代码，不接受用户自由输入或完整业务对象。
        if (!validCode(bizType) || bizId == null || bizId <= 0 || !validCode(newStatus)
                || (oldStatus != null && !validCode(oldStatus)) || reason == null
                || (sourceOrgId != null && sourceOrgId <= 0) || (targetOrgId != null && targetOrgId <= 0)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "业务历史参数不正确");
        }
        BizHistory history = new BizHistory();
        history.setBizType(bizType);
        history.setBizId(bizId);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setUserId(user.getUserId());
        history.setRoleCode(actingRole.getCode());
        history.setSourceOrgId(sourceOrgId);
        history.setTargetOrgId(targetOrgId);
        history.setReason(reason.name());
        mapper.insert(history);
    }
    private boolean validCode(String value) {
        return value != null && value.matches("[A-Z0-9_]{1,64}");
    }
}
