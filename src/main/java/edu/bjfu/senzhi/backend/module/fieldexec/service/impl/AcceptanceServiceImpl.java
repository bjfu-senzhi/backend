package edu.bjfu.senzhi.backend.module.fieldexec.service.impl;

import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceQuery;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceReviewRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceSubmitRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.entity.TaskAcceptance;
import edu.bjfu.senzhi.backend.module.fieldexec.enums.AcceptanceStatus;
import edu.bjfu.senzhi.backend.module.fieldexec.mapper.GpsCheckLogMapper;
import edu.bjfu.senzhi.backend.module.fieldexec.mapper.FieldObservationMapper;
import edu.bjfu.senzhi.backend.module.fieldexec.mapper.TaskAcceptanceMapper;
import edu.bjfu.senzhi.backend.module.fieldexec.service.AcceptanceService;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.AcceptanceVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 成果验收服务实现。
 *
 * <p>提交验收红线：全部必到点完成（或有管理者批准的例外）且材料齐全，才允许提交。
 * 服务端自行核验，不轻信前端传入值。退回需补正时新建一条记录并指向上一条，
 * 保留完整提交历史。</p>
 *
 * <p>说明：必到点总数来自 M7 任务快照，当前 M7 表未建，暂以"存在 GPS 实测到达记录 +
 * 已提交观察记录"作为完整性依据；M7 就绪后可在此接入真实必到点数量。</p>
 */
@Service
public class AcceptanceServiceImpl implements AcceptanceService {

    private final TaskAcceptanceMapper mapper;
    private final GpsCheckLogMapper gpsCheckMapper;
    private final FieldObservationMapper observationMapper;

    public AcceptanceServiceImpl(TaskAcceptanceMapper mapper,
                                  GpsCheckLogMapper gpsCheckMapper,
                                  FieldObservationMapper observationMapper) {
        this.mapper = mapper;
        this.gpsCheckMapper = gpsCheckMapper;
        this.observationMapper = observationMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AcceptanceVO submit(AcceptanceSubmitRequest request, Long submitterId) {
        if (request == null || request.getTaskId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "taskId 不能为空");
        }

        // 服务端核验完整性（不轻信前端传值）
        long arrived = gpsCheckMapper.countArrivedByTask(request.getTaskId());
        long observations = observationMapper.countSubmittedByTask(request.getTaskId());

        boolean exceptionApproved = Boolean.TRUE.equals(request.getExceptionApproved());
        if (Boolean.TRUE.equals(request.getExceptionApproved())
                && (request.getExceptionProof() == null || request.getExceptionProof().trim().isEmpty())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "声明例外批准时必须提供例外凭据");
        }

        boolean allRequiredSitesDone = arrived > 0;
        if (!allRequiredSitesDone && !exceptionApproved) {
            throw new BizException(ErrorCode.CONFLICT,
                    "尚无必到点的 GPS 实测到达记录，且未提供管理者批准的例外，不能提交验收");
        }
        boolean materialComplete = observations > 0;
        if (!materialComplete) {
            throw new BizException(ErrorCode.CONFLICT, "现场观察材料未提交，不能提交验收");
        }

        // 保留提交历史：新版本指向上一版
        TaskAcceptance latest = mapper.selectLatestByTask(request.getTaskId());
        boolean resubmit = latest != null
                && (AcceptanceStatus.NEED_FIX.getCode().equals(latest.getStatus())
                    || AcceptanceStatus.REJECTED.getCode().equals(latest.getStatus()));

        TaskAcceptance entity = new TaskAcceptance();
        entity.setTaskId(request.getTaskId());
        entity.setTaskSnapshotVer(request.getTaskSnapshotVer());
        entity.setSubmitterId(submitterId);
        entity.setUnitId(request.getUnitId());
        entity.setStatus(AcceptanceStatus.SUBMITTED.getCode());
        entity.setSubmitAt(LocalDateTime.now());
        entity.setAllRequiredSitesDone(allRequiredSitesDone ? 1 : 0);
        entity.setExceptionApproved(exceptionApproved ? 1 : 0);
        entity.setMaterialComplete(materialComplete ? 1 : 0);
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
        if (!AcceptanceStatus.SUBMITTED.getCode().equals(entity.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "只有已提交的验收记录才能审核");
        }

        entity.setStatus(target.getCode());
        entity.setReviewerId(reviewerId);
        entity.setReviewAt(LocalDateTime.now());
        entity.setOpinion(request.getOpinion());
        mapper.update(entity);
        return toVO(entity);
    }

    @Override
    public PageResult<AcceptanceVO> page(AcceptanceQuery query, Long unitId, boolean admin) {
        long total = mapper.countPage(query, unitId, admin);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L, query.getSafePage(), query.getSafePageSize());
        }
        int page = query.resolveValidPage(total);
        query.setPage(page);
        List<TaskAcceptance> rows = mapper.selectPage(query, unitId, admin);
        List<AcceptanceVO> records = new ArrayList<>(rows.size());
        for (TaskAcceptance row : rows) {
            records.add(toVO(row));
        }
        return PageResult.of(records, total, page, query.getSafePageSize());
    }

    @Override
    public AcceptanceVO detail(Long id, Long unitId, boolean admin) {
        TaskAcceptance entity = mapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "验收记录不存在");
        }
        if (!admin && unitId != null && !unitId.equals(entity.getUnitId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权查看其他单位的验收记录");
        }
        return toVO(entity);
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
