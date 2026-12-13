package edu.bjfu.senzhi.backend.module.audit.service;
import edu.bjfu.senzhi.backend.module.audit.entity.OperationLog;
import edu.bjfu.senzhi.backend.module.audit.mapper.OperationLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 独立事务保存操作日志：业务失败时仍能记录失败。 */
@Service
public class AuditRecordService {
    private final OperationLogMapper mapper;
    public AuditRecordService(OperationLogMapper mapper) {
        this.mapper = mapper;
    }
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void save(OperationLog record) {
        mapper.insert(record);
    }
}
