package edu.bjfu.senzhi.backend.module.audit.service;

import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.module.audit.entity.OperationLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 识别任务创建成功不代表识别成功；单独记录引擎实际结果。 */
@Service
public class ApiCallAuditService {
    private static final Logger LOG = LoggerFactory.getLogger(ApiCallAuditService.class);
    private final AuditRecordService records;
    public ApiCallAuditService(AuditRecordService records) { this.records = records; }

    public void recognitionResult(String type, Long taskId, boolean success, boolean blocked) {
        OperationLog log = new OperationLog();
        log.setBizType("AUDIO".equals(type) ? "AUDIO" : "IDENTIFY");
        log.setBizId(taskId);
        log.setOperation(blocked ? "CONFIG_BLOCKED" : "MOCK_CALL");
        log.setResult(success ? "SUCCESS" : "FAILURE");
        if (!success) log.setErrorCode(blocked ? "CONFIG_BLOCKED" : "MOCK_FAILED");
        LoginUser user = AuthContext.get();
        if (user != null) {
            log.setUserId(user.getUserId());
            if (user.getRoles().size() == 1) log.setRoleCode(user.getRoles().iterator().next());
        }
        // 事务提交后再记录，避免把回滚的任务写成成功。
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { save(log); }
            });
        } else {
            save(log);
        }
    }
    private void save(OperationLog log) {
        try { records.save(log); }
        catch (RuntimeException e) { LOG.error("M9 recognition audit write failed"); }
    }
}
