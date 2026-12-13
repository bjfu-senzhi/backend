package edu.bjfu.senzhi.backend.module.fieldexec.service.impl;

import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.audit.service.BizHistoryService;
import edu.bjfu.senzhi.backend.module.audit.service.HistoryReason;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceQuery;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceReviewRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceSubmitRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.entity.TaskAcceptance;
import edu.bjfu.senzhi.backend.module.fieldexec.enums.AcceptanceStatus;
import edu.bjfu.senzhi.backend.module.export.dto.FieldScope;
import edu.bjfu.senzhi.backend.module.export.service.FieldReportService;
import edu.bjfu.senzhi.backend.module.fieldexec.mapper.TaskAcceptanceMapper;
import edu.bjfu.senzhi.backend.module.fieldexec.service.AcceptanceService;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.AcceptanceVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 成果验收服务实现。
 *
 * <p>提交验收红线：全部必到点完成（或有管理者批准的例外）且材料齐全，才允许提交。
 * 服务端自行核验，不轻信前端传入值。退回需补正时新建一条记录并指向上一条，
 * 保留完整提交历史。</p>
 *
 */
@Service
public class AcceptanceServiceImpl implements AcceptanceService {

    private final TaskAcceptanceMapper mapper;
    private final FieldReportService reports;
    private final BizHistoryService history;

    public AcceptanceServiceImpl(TaskAcceptanceMapper mapper, FieldReportService reports, BizHistoryService history) {
        this.mapper = mapper;
        this.reports = reports;
        this.history = history;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AcceptanceVO submit(AcceptanceSubmitRequest request, Long submitterId) {
        if (request == null || request.getTaskId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "taskId 不能为空");
        }

        if (request.getRemark() != null && request.getRemark().length() > 1000) {
            throw new BizException(ErrorCode.BAD_REQUEST, "现场总结限 1000 字");
        }
        mapper.lockTask(request.getTaskId());
        Map<String,Object> plan = reports.evidence(request.getTaskId());
        requireEligibleTask(plan);
        requireComplete(plan);
        if (request.getTaskSnapshotVer() != null && !request.getTaskSnapshotVer().equals(plan.get("version"))) {
            throw new BizException(ErrorCode.CONFLICT, "计划版本已变化，请刷新");
        }
        TaskAcceptance latest = mapper.selectLatestByTask(request.getTaskId());
        boolean resubmit = latest != null;
        if (resubmit && plan.get("version").equals(latest.getTaskSnapshotVer())
                && !"NEED_FIX".equals(latest.getStatus()) && !"REJECTED".equals(latest.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "已提交或通过的任务不能重复提交");
        }
        TaskAcceptance entity = new TaskAcceptance();
        entity.setTaskId(request.getTaskId());
        entity.setTaskSnapshotVer((String)plan.get("version"));
        entity.setSubmitterId(submitterId);
        entity.setUnitId(((Number)plan.get("orgId")).longValue());
        entity.setStatus(AcceptanceStatus.SUBMITTED.getCode());
        entity.setSubmitAt(LocalDateTime.now());
        entity.setAllRequiredSitesDone(Boolean.TRUE.equals(plan.get("usedException")) ? 0 : 1);
        entity.setExceptionApproved(Boolean.TRUE.equals(plan.get("usedException")) ? 1 : 0);
        entity.setMaterialComplete(1);
        entity.setOpinion(request.getRemark());
        entity.setPrevAcceptanceId(resubmit ? latest.getId() : null);
        mapper.insert(entity);
        return toVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AcceptanceVO review(Long id, AcceptanceReviewRequest request, Long reviewerId) {
        if (request == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "审核请求不能为空");
        }
        AcceptanceStatus target = AcceptanceStatus.fromCode(request.getStatus());
        if (target == null || (target != AcceptanceStatus.APPROVED
                && target != AcceptanceStatus.NEED_FIX && target != AcceptanceStatus.REJECTED)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "审核目标状态不合法");
        }
        if ((target == AcceptanceStatus.NEED_FIX || target == AcceptanceStatus.REJECTED)
                && (request.getOpinion() == null || request.getOpinion().trim().isEmpty())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "退回或驳回必须填写具体意见");
        }

        TaskAcceptance entity = mapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "验收记录不存在");
        }
        mapper.lockTask(entity.getTaskId());
        Map<String,Object> plan = reports.evidence(entity.getTaskId());
        checkUnit(entity, plan);
        if (!Boolean.TRUE.equals(plan.get("canReview"))) {
            throw new BizException(ErrorCode.FORBIDDEN, "需要本单位管理权限");
        }
        TaskAcceptance latest = mapper.selectLatestByTask(entity.getTaskId());
        if (latest == null || !id.equals(latest.getId())) {
            throw new BizException(ErrorCode.CONFLICT, "只可审核最近一次提交");
        }
        if (request.getOpinion() != null && request.getOpinion().length() > 1000) {
            throw new BizException(ErrorCode.BAD_REQUEST, "验收意见限 1000 字");
        }
        if (target == AcceptanceStatus.APPROVED) {
            requireEligibleTask(plan);
            requireComplete(plan);
            if (!plan.get("version").equals(entity.getTaskSnapshotVer())) {
                throw new BizException(ErrorCode.CONFLICT, "验收版本与当前计划不一致");
            }
        }
        if (!AcceptanceStatus.SUBMITTED.getCode().equals(entity.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "只有已提交的验收记录才能审核");
        }

        entity.setStatus(target.getCode());
        entity.setReviewerId(reviewerId);
        entity.setReviewAt(LocalDateTime.now());
        entity.setOpinion(request.getOpinion());
        if (mapper.update(entity) != 1) {
            throw new BizException(ErrorCode.CONFLICT, "该验收记录已被审核，请刷新");
        }
        RoleCode role = AuthContext.isSuperAdmin() ? RoleCode.SUPER_ADMIN : RoleCode.ORG_ADMIN;
        HistoryReason reason = target == AcceptanceStatus.APPROVED ? HistoryReason.APPROVE
                : target == AcceptanceStatus.NEED_FIX ? HistoryReason.RETURN_FOR_SUPPLEMENT : HistoryReason.REJECT;
        history.record("ACCEPTANCE", id, AcceptanceStatus.SUBMITTED.getCode(), target.getCode(),
                role, entity.getUnitId(), entity.getUnitId(), reason);
        return toVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resolveException(long taskId, long id, AcceptanceReviewRequest request) {
        mapper.lockTask(taskId);
        Map<String,Object> plan = reports.plan(taskId);
        if (!Boolean.TRUE.equals(plan.get("canReview"))) throw new BizException(ErrorCode.FORBIDDEN);
        if (request == null || (!"APPROVED".equals(request.getStatus()) && !"REJECTED".equals(request.getStatus()))
                || request.getOpinion() == null || request.getOpinion().trim().isEmpty() || request.getOpinion().length() > 1000) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请选择例外结论并填写 1 至 1000 字的原因");
        }
        if (mapper.resolveException(taskId, id, request.getStatus()) != 1) {
            throw new BizException(ErrorCode.CONFLICT, "当前任务没有这条待处理例外");
        }
        mapper.recordExceptionDecision(id, FieldScope.current().getUserId(), request.getStatus(), request.getOpinion().trim());
    }

    @Override
    public PageResult<AcceptanceVO> page(AcceptanceQuery query) {
        FieldScope scope = FieldScope.current();
        long total = mapper.countPage(query, scope);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L, query.getSafePage(), query.getSafePageSize());
        }
        int page = query.resolveValidPage(total);
        query.setPage(page);
        List<TaskAcceptance> rows = mapper.selectPage(query, scope);
        List<AcceptanceVO> records = new ArrayList<>(rows.size());
        for (TaskAcceptance row : rows) {
            records.add(toVO(row));
        }
        return PageResult.of(records, total, page, query.getSafePageSize());
    }

    @Override
    public AcceptanceVO detail(Long id) {
        TaskAcceptance entity = mapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "验收记录不存在");
        }
        checkUnit(entity, reports.plan(entity.getTaskId()));
        return toVO(entity);
    }

    private void checkUnit(TaskAcceptance row, Map<String,Object> plan) {
        if (row.getUnitId() != null && row.getUnitId().longValue() != ((Number)plan.get("orgId")).longValue()) {
            throw new BizException(ErrorCode.NOT_FOUND, "验收记录不属于该任务单位");
        }
    }

    private void requireEligibleTask(Map<String,Object> plan) {
        String status = (String)plan.get("status");
        if ("DRAFT".equals(status) || "CANCELLED".equals(status) || "COMPLETED".equals(status)) {
            throw new BizException(ErrorCode.CONFLICT, "当前任务状态不能提交或通过验收");
        }
    }

    private void requireComplete(Map<String,Object> plan) {
        List<?> blockers = (List<?>)plan.get("blockers");
        if (!blockers.isEmpty()) throw new BizException(ErrorCode.CONFLICT, blockers.toString());
    }

    private AcceptanceVO toVO(TaskAcceptance e) {
        AcceptanceVO vo = new AcceptanceVO();
        vo.setId(e.getId());
        vo.setTaskId(e.getTaskId());
        vo.setTaskSnapshotVer(e.getTaskSnapshotVer());
        vo.setSubmitterId(e.getSubmitterId());
        vo.setReviewerId(e.getReviewerId());
        vo.setStatus(e.getStatus());
        AcceptanceStatus status = AcceptanceStatus.fromCode(e.getStatus());
        vo.setStatusName(status == null ? e.getStatus() : status.getDisplayName());
        vo.setSubmitAt(e.getSubmitAt());
        vo.setReviewAt(e.getReviewAt());
        vo.setAllRequiredSitesDone(Integer.valueOf(1).equals(e.getAllRequiredSitesDone()));
        vo.setExceptionApproved(Integer.valueOf(1).equals(e.getExceptionApproved()));
        vo.setMaterialComplete(Integer.valueOf(1).equals(e.getMaterialComplete()));
        vo.setOpinion(e.getOpinion());
        vo.setPrevAcceptanceId(e.getPrevAcceptanceId());
        vo.setCreatedAt(e.getCreatedAt());
        return vo;
    }
}
