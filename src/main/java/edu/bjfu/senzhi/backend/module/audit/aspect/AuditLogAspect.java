package edu.bjfu.senzhi.backend.module.audit.aspect;
import edu.bjfu.senzhi.backend.module.audit.annotation.AuditLog;
import edu.bjfu.senzhi.backend.module.audit.entity.OperationLog;
import edu.bjfu.senzhi.backend.module.audit.service.AuditRecordService;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 环绕通知：执行前取得身份，执行后根据实际结果生成日志。 */
@Aspect
@Component
@Order(0)
public class AuditLogAspect {
    private static final Logger LOG = LoggerFactory.getLogger(AuditLogAspect.class);
    private final AuditRecordService records;
    public AuditLogAspect(AuditRecordService records) {
        this.records = records;
    }

    @Around(value = "@annotation(auditLog)", argNames = "joinPoint,auditLog")
    public Object around(ProceedingJoinPoint joinPoint, AuditLog auditLog) throws Throwable {
        // 约定仅标记最外层 Controller 或事务 Service；内层事务尚未提交，不能标记为成功。
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            LOG.warn("M9: audit annotation inside active transaction; move it to the outer entry point");
            return joinPoint.proceed();
        }
        OperationLog log = new OperationLog();
        log.setBizType(auditLog.bizType());
        log.setOperation(auditLog.operation());
        Object[] args = joinPoint.getArgs();
        log.setBizId(readId(args, auditLog.idArg()));
        log.setSourceOrgId(readId(args, auditLog.sourceOrgArg()));
        log.setTargetOrgId(readId(args, auditLog.targetOrgArg()));
        if (log.getSourceOrgId() != null && log.getTargetOrgId() != null) {
            if (log.getSourceOrgId().equals(log.getTargetOrgId())) {
                log.setCrossOrg(0);
            } else {
                log.setCrossOrg(1);
            }
        }
        LoginUser user = AuthContext.get();
        if (user != null) {
            log.setUserId(user.getUserId());
            log.setRoleCode(resolveRole(user, args, auditLog));
        }
        Object result;
        try {
            // 调用原来的业务方法，不改变返回结果和异常。
            result = joinPoint.proceed();
        } catch (Throwable e) {
            log.setResult("FAILURE");
            if (e instanceof BizException) {
                log.setErrorCode("BUSINESS_" + ((BizException) e).getCode());
            } else {
                log.setErrorCode("INTERNAL_ERROR");
            }
            saveSafely(log);
            throw e;
        }
        log.setResult("SUCCESS");
        Object data = result;
        if (result instanceof Result) {
            Result<?> response = (Result<?>) result;
            if (response.getCode() != 200) {
                log.setResult("FAILURE");
                log.setErrorCode("BUSINESS_" + response.getCode());
            }
            data = response.getData();
        }
        if (auditLog.resultId() && log.getBizId() == null && "SUCCESS".equals(log.getResult())) {
            Object id = data instanceof java.util.Map ? ((java.util.Map<?, ?>) data).get("id") : data;
            if (id instanceof Long && (Long) id > 0) {
                log.setBizId((Long) id);
            }
        }
        if (data instanceof BatchDeleteResult) {
            BatchDeleteResult batch = (BatchDeleteResult) data;
            log.setSuccessCount(batch.getSuccessCount());
            log.setFailCount(batch.getFailCount());
            if (batch.getFailCount() > 0) {
                if ("SUCCESS".equals(log.getResult())) {
                    if (batch.getSuccessCount() > 0) {
                        log.setResult("PARTIAL");
                    } else {
                        log.setResult("FAILURE");
                    }
                }
                log.setErrorCode("BATCH_HAS_FAILURES");
                // 只记录失败ID和受控原因，绝不记录名称、任意参数或异常原文。
                StringBuilder details = new StringBuilder();
                if (batch.getFailures() != null) {
                    for (BatchDeleteResult.FailureItem item : batch.getFailures()) {
                        if (item == null || details.length() > 5000) {
                            continue;
                        }
                        String reason = "ITEM_FAILED";
                        if ("NOT_FOUND_OR_ARCHIVED".equals(item.getReason())) {
                            reason = "NOT_FOUND_OR_ARCHIVED";
                        } else if ("FORBIDDEN".equals(item.getReason())) {
                            reason = "FORBIDDEN";
                        } else if ("STATE_CONFLICT".equals(item.getReason())) {
                            reason = "STATE_CONFLICT";
                        }
                        details.append(item.getId()).append(":").append(reason).append(";");
                    }
                }
                log.setFailureDetails(details.toString());
            }
        }
        saveSafely(log);
        return result;
    }

    private Long readId(Object[] args, int index) {
        if (index < 0 || index >= args.length) { return null; }
        Object value = args[index];
        if (value instanceof Long) {
            Long id = (Long) value;
            if (id > 0) { return id; }
        }
        return null;
    }

    private String resolveRole(LoginUser user, Object[] args, AuditLog annotation) {
        String role = annotation.role();
        int index = annotation.roleArg();
        if (index >= 0 && index < args.length && args[index] instanceof RoleCode) {
            RoleCode code = (RoleCode) args[index];
            role = code.getCode();
        }
        if (role != null && !role.isEmpty()) {
            if (user.getRoles().contains(role) || (user.isSuperAdmin() && "SUPER_ADMIN".equals(role))) {
                return role;
            }
            return null;
        }
        // 多角色不能任意猜测实际执行身份；由调用方明确传入。
        if (user.getRoles().size() == 1) {
            for (String code : user.getRoles()) { return code; }
        }
        return null;
    }

    private void saveSafely(OperationLog log) {
        try {
            records.save(log);
        } catch (RuntimeException e) {
            // 操作日志写入失败不能伪装成业务失败，也不输出可能含敏感信息的异常内容。
            LOG.error("M9 operation log write failed; check audit table and database");
        }
    }
}
