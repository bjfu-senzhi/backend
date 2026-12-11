package edu.bjfu.senzhi.backend.module.audit.service;
import edu.bjfu.senzhi.backend.module.audit.dto.AuditPageQuery;
import edu.bjfu.senzhi.backend.module.audit.entity.OperationLog;
import edu.bjfu.senzhi.backend.module.audit.entity.BizHistory;
import edu.bjfu.senzhi.backend.module.audit.mapper.OperationLogMapper;
import edu.bjfu.senzhi.backend.module.audit.mapper.BizHistoryMapper;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.LinkedHashSet;
import java.util.Set;

/** 管理端查询和受控归档。归档只是修改标记，不物理删除。 */
@Service
public class AuditQueryService {
    private final OperationLogMapper logs;
    private final BizHistoryMapper histories;
    public AuditQueryService(OperationLogMapper logs, BizHistoryMapper histories) {
        this.logs = logs;
        this.histories = histories;
    }
    private Long requireSuperAdmin() {
        Long userId = AuthContext.getCurrentUserId();
        if (!AuthContext.isSuperAdmin()) { throw new BizException(ErrorCode.FORBIDDEN); }
        return userId;
    }
    private void validate(AuditPageQuery q) {
        if (q.getStartTime() != null && q.getEndTime() != null && q.getStartTime().isAfter(q.getEndTime())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "开始时间不能晚于结束时间");
        }
        if ((q.getUserId() != null && q.getUserId() <= 0) || (q.getBizId() != null && q.getBizId() <= 0)
                || (q.getBizType() != null && !q.getBizType().isEmpty() && !q.getBizType().matches("[A-Z0-9_]{1,64}"))) {
            throw new BizException(ErrorCode.BAD_REQUEST, "查询参数不正确");
        }
    }
    @Transactional(readOnly = true)
    public PageResult<OperationLog> listLogs(AuditPageQuery q) {
        requireSuperAdmin();
        validate(q);
        long total = logs.count(q);
        int page = q.resolveValidPage(total);
        int size = q.getSafePageSize();
        long offset = (long) (page - 1) * size;
        return PageResult.of(logs.list(q, offset, size), total, page, size);
    }
    @Transactional(readOnly = true)
    public PageResult<BizHistory> listHistories(AuditPageQuery q) {
        requireSuperAdmin();
        validate(q);
        long total = histories.count(q);
        int page = q.resolveValidPage(total);
        int size = q.getSafePageSize();
        long offset = (long) (page - 1) * size;
        return PageResult.of(histories.list(q, offset, size), total, page, size);
    }
    public OperationLog logDetail(Long id) {
        requireSuperAdmin();
        OperationLog record = logs.findById(id);
        if (record == null) { throw new BizException(ErrorCode.NOT_FOUND); }
        return record;
    }
    public BizHistory historyDetail(Long id) {
        requireSuperAdmin();
        BizHistory record = histories.findById(id);
        if (record == null) { throw new BizException(ErrorCode.NOT_FOUND); }
        return record;
    }
    private Set<Long> checkedIds(BatchDeleteRequest request) {
        if (request == null || request.getIds() == null || request.getIds().isEmpty() || request.getIds().size() > 100) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请选择1至100条记录");
        }
        if (request.getReason() != null && !request.getReason().isEmpty() && !"ADMIN_ARCHIVE".equals(request.getReason())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "归档原因请使用 ADMIN_ARCHIVE");
        }
        Set<Long> ids = new LinkedHashSet<Long>();
        for (Long id : request.getIds()) {
            if (id == null || id <= 0) { throw new BizException(ErrorCode.BAD_REQUEST, "记录ID不正确"); }
            ids.add(id);
        }
        return ids;
    }
    @Transactional
    public BatchDeleteResult archiveLogs(BatchDeleteRequest request) {
        Long userId = requireSuperAdmin();
        BatchDeleteResult result = new BatchDeleteResult();
        for (Long id : checkedIds(request)) {
            if (logs.archive(id, userId) == 1) {
                result.addSuccess();
            } else {
                result.addFailure(id, null, "NOT_FOUND_OR_ARCHIVED");
            }
        }
        return result;
    }
    @Transactional
    public BatchDeleteResult archiveHistories(BatchDeleteRequest request) {
        Long userId = requireSuperAdmin();
        BatchDeleteResult result = new BatchDeleteResult();
        for (Long id : checkedIds(request)) {
            if (histories.archive(id, userId) == 1) {
                result.addSuccess();
            } else {
                result.addFailure(id, null, "NOT_FOUND_OR_ARCHIVED");
            }
        }
        return result;
    }
}
