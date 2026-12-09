package edu.bjfu.senzhi.backend.module.identify.service.impl;

import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyCreateRequest;
import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyQuery;
import edu.bjfu.senzhi.backend.module.identify.entity.IdentifyResult;
import edu.bjfu.senzhi.backend.module.identify.entity.IdentifyTask;
import edu.bjfu.senzhi.backend.module.identify.enums.IdentifyStatus;
import edu.bjfu.senzhi.backend.module.identify.enums.IdentifyType;
import edu.bjfu.senzhi.backend.module.identify.mapper.IdentifyResultMapper;
import edu.bjfu.senzhi.backend.module.identify.mapper.IdentifyTaskMapper;
import edu.bjfu.senzhi.backend.module.identify.service.IdentifyService;
import edu.bjfu.senzhi.backend.module.identify.service.IdentifyTaskRunner;
import edu.bjfu.senzhi.backend.module.identify.vo.IdentifyResultVO;
import edu.bjfu.senzhi.backend.module.identify.vo.IdentifyTaskVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 识别任务服务：新建任务、查详情、分页、失败重试。
 *
 * <p>执行是同步的：create() 内部调用 runner 跑完后才返回，
 * 所以前端拿到任务 ID 时，任务通常已经是 SUCCESS 或 FAILED。</p>
 */
@Service
public class IdentifyServiceImpl implements IdentifyService {

    private static final String ENGINE_MOCK = "MOCK";

    private final IdentifyTaskMapper taskMapper;
    private final IdentifyResultMapper resultMapper;
    private final IdentifyTaskRunner taskRunner;

    public IdentifyServiceImpl(IdentifyTaskMapper taskMapper,
                               IdentifyResultMapper resultMapper,
                               IdentifyTaskRunner taskRunner) {
        this.taskMapper = taskMapper;
        this.resultMapper = resultMapper;
        this.taskRunner = taskRunner;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(IdentifyCreateRequest request, Long userId) {
        IdentifyType type = IdentifyType.fromCode(request.getIdentifyType());
        if (type == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不支持的识别类型：" + request.getIdentifyType());
        }
        if (type != IdentifyType.DRONE_COUNT && request.getTargetCount() != null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "只有无人机计数支持目标数量");
        }
        if (type == IdentifyType.DRONE_COUNT
                && request.getTargetCount() != null && request.getTargetCount() <= 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "目标数量必须大于 0");
        }

        IdentifyTask task = new IdentifyTask();
        task.setFileId(request.getFileId());
        task.setIdentifyType(type.getCode());
        task.setStatus(IdentifyStatus.PENDING.getCode());
        task.setEngine(ENGINE_MOCK);
        task.setMockFlag(true);
        task.setTargetCount(type == IdentifyType.DRONE_COUNT ? request.getTargetCount() : null);
        task.setUserId(userId);
        taskMapper.insert(task);

        boolean simulateFail = Boolean.TRUE.equals(request.getSimulateFail());
        taskRunner.run(task.getId(), simulateFail);
        return task.getId();
    }

    @Override
    public IdentifyTaskVO getDetail(Long taskId, Long userId, boolean admin) {
        IdentifyTask task = requireTask(taskId, userId, admin);
        IdentifyTaskVO vo = toVO(task);
        vo.setResults(toResultVOs(resultMapper.selectByTaskId(taskId)));
        return vo;
    }

    @Override
    public PageResult<IdentifyTaskVO> page(IdentifyQuery query, Long userId, boolean admin) {
        long total = taskMapper.countPage(query, userId, admin);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L, query.getSafePage(), query.getSafePageSize());
        }
        // 页码越界时回退到最后一页（例如删除了末页数据）
        int page = query.resolveValidPage(total);
        query.setPage(page);
        List<IdentifyTask> tasks = taskMapper.selectPage(query, userId, admin);

        List<Long> taskIds = new ArrayList<>(tasks.size());
        for (IdentifyTask task : tasks) {
            taskIds.add(task.getId());
        }
        List<IdentifyResult> results = taskIds.isEmpty()
                ? Collections.emptyList() : resultMapper.selectByTaskIds(taskIds);

        List<IdentifyTaskVO> records = new ArrayList<>(tasks.size());
        for (IdentifyTask task : tasks) {
            IdentifyTaskVO vo = toVO(task);
            vo.setResults(toResultVOs(filterByTask(results, task.getId())));
            records.add(vo);
        }
        return PageResult.of(records, total, page, query.getSafePageSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IdentifyTaskVO retry(Long taskId, Long userId, boolean admin) {
        IdentifyTask origin = requireTask(taskId, userId, admin);
        if (!IdentifyStatus.FAILED.getCode().equals(origin.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "只有识别失败的任务可以重试");
        }

        // 重试不是改原任务，而是新建一条并记下 retry_of_task_id，原结果保留
        IdentifyTask retryTask = new IdentifyTask();
        retryTask.setFileId(origin.getFileId());
        retryTask.setIdentifyType(origin.getIdentifyType());
        retryTask.setStatus(IdentifyStatus.PENDING.getCode());
        retryTask.setEngine(origin.getEngine());
        retryTask.setMockFlag(origin.getMockFlag());
        retryTask.setTargetCount(origin.getTargetCount());
        retryTask.setRetryOfTaskId(origin.getId());
        retryTask.setUserId(userId);
        taskMapper.insert(retryTask);

        taskRunner.run(retryTask.getId(), false);
        return getDetail(retryTask.getId(), userId, admin);
    }

    /** 查任务并检查数据权限：本人或管理员才能看。 */
    private IdentifyTask requireTask(Long taskId, Long userId, boolean admin) {
        IdentifyTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "识别任务不存在");
        }
        if (!admin && !task.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权查看他人的识别任务");
        }
        return task;
    }

    private List<IdentifyResult> filterByTask(List<IdentifyResult> results, Long taskId) {
        List<IdentifyResult> matched = new ArrayList<>();
        for (IdentifyResult result : results) {
            if (taskId.equals(result.getTaskId())) {
                matched.add(result);
            }
        }
        return matched;
    }

    private IdentifyTaskVO toVO(IdentifyTask task) {
        IdentifyTaskVO vo = new IdentifyTaskVO();
        vo.setId(task.getId());
        vo.setFileId(task.getFileId());
        vo.setIdentifyType(task.getIdentifyType());
        IdentifyType type = IdentifyType.fromCode(task.getIdentifyType());
        vo.setIdentifyTypeName(type == null ? task.getIdentifyType() : type.getDisplayName());
        vo.setStatus(task.getStatus());
        IdentifyStatus status = IdentifyStatus.fromCode(task.getStatus());
        vo.setStatusName(status == null ? task.getStatus() : status.getDisplayName());
        vo.setEngine(task.getEngine());
        vo.setEngineName("模拟引擎");
        vo.setMockFlag(task.getMockFlag());
        vo.setTargetCount(task.getTargetCount());
        vo.setRetryOfTaskId(task.getRetryOfTaskId());
        vo.setErrorMsg(task.getErrorMsg());
        vo.setStartedAt(task.getStartedAt());
        vo.setFinishedAt(task.getFinishedAt());
        vo.setUserId(task.getUserId());
        vo.setCreatedAt(task.getCreatedAt());
        return vo;
    }

    private List<IdentifyResultVO> toResultVOs(List<IdentifyResult> results) {
        List<IdentifyResultVO> vos = new ArrayList<>(results.size());
        for (IdentifyResult result : results) {
            IdentifyResultVO vo = new IdentifyResultVO();
            vo.setId(result.getId());
            vo.setRankNo(result.getRankNo());
            vo.setSpeciesId(result.getSpeciesId());
            vo.setSpeciesName(result.getSpeciesName());
            vo.setLatinName(result.getLatinName());
            vo.setScore(result.getScore());
            vo.setBboxJson(result.getBboxJson());
            vo.setIndividualCode(result.getIndividualCode());
            vos.add(vo);
        }
        return vos;
    }
}
