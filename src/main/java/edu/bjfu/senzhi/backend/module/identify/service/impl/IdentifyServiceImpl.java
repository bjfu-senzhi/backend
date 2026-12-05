package edu.bjfu.senzhi.backend.module.identify.service.impl;

import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyCreateRequest;
import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyQuery;
import edu.bjfu.senzhi.backend.module.identify.entity.IdentifyResult;
import edu.bjfu.senzhi.backend.module.identify.entity.IdentifyTask;
import edu.bjfu.senzhi.backend.module.identify.enums.IdentifyEngine;
import edu.bjfu.senzhi.backend.module.identify.enums.IdentifyStatus;
import edu.bjfu.senzhi.backend.module.identify.enums.IdentifyType;
import edu.bjfu.senzhi.backend.module.identify.mapper.IdentifyResultMapper;
import edu.bjfu.senzhi.backend.module.identify.mapper.IdentifyTaskMapper;
import edu.bjfu.senzhi.backend.module.identify.service.IdentifyService;
import edu.bjfu.senzhi.backend.module.identify.service.IdentifyTaskRunner;
import edu.bjfu.senzhi.backend.module.identify.vo.IdentifyResultVO;
import edu.bjfu.senzhi.backend.module.identify.vo.IdentifyTaskVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.PreDestroy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 识别任务服务实现。
 *
 * <p>默认同步执行（PENDING→PROCESSING→SUCCESS/FAILED 在一次事务里完成），
 * 通过 identify.async.enabled=true 可切换为“先提交任务、事务提交后再异步执行”，
 * 此时前端按 1s 轮询任务详情。两种模式共用 {@link IdentifyTaskRunner}。</p>
 */
@Service
public class IdentifyServiceImpl implements IdentifyService {

    private static final Logger log = LoggerFactory.getLogger(IdentifyServiceImpl.class);

    private final IdentifyTaskMapper taskMapper;
    private final IdentifyResultMapper resultMapper;
    private final IdentifyTaskRunner taskRunner;

    private final boolean asyncEnabled;
    private final String engineCode;

    private volatile ExecutorService executor;

    public IdentifyServiceImpl(IdentifyTaskMapper taskMapper,
                               IdentifyResultMapper resultMapper,
                               IdentifyTaskRunner taskRunner,
                               @Value("${identify.async.enabled:false}") boolean asyncEnabled,
                               @Value("${identify.engine:MOCK}") String engineCode) {
        this.taskMapper = taskMapper;
        this.resultMapper = resultMapper;
        this.taskRunner = taskRunner;
        this.asyncEnabled = asyncEnabled;
        this.engineCode = engineCode;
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
        if (request.getTargetCount() != null && request.getTargetCount() <= 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "目标数量必须大于 0");
        }

        IdentifyEngine engine = IdentifyEngine.fromCode(engineCode);
        IdentifyTask task = new IdentifyTask();
        task.setFileId(request.getFileId());
        task.setIdentifyType(type.getCode());
        task.setStatus(IdentifyStatus.PENDING.getCode());
        task.setEngine(engine.getCode());
        task.setMockFlag(engine.isMock());
        task.setTargetCount(type == IdentifyType.DRONE_COUNT ? request.getTargetCount() : null);
        task.setUserId(userId);
        taskMapper.insert(task);

        boolean simulateFail = Boolean.TRUE.equals(request.getSimulateFail()) && engine.isMock();
        dispatch(task.getId(), simulateFail);
        return task.getId();
    }

    @Override
    public IdentifyTaskVO getDetail(Long taskId, Long userId, boolean admin) {
        IdentifyTask task = requireAccessible(taskId, userId, admin);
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
        int page = query.resolveValidPage(total);
        // resolveValidPage 会把越界页码回退，这里同步回查询对象，保证 LIMIT 正确
        query.setPage(page);
        List<IdentifyTask> tasks = taskMapper.selectPage(query, userId, admin);
        if (tasks.isEmpty()) {
            return PageResult.of(Collections.emptyList(), total, page, query.getSafePageSize());
        }

        List<Long> taskIds = tasks.stream().map(IdentifyTask::getId).collect(Collectors.toList());
        List<IdentifyResult> results = resultMapper.selectByTaskIds(taskIds);
        List<IdentifyTaskVO> records = new ArrayList<>(tasks.size());
        for (IdentifyTask task : tasks) {
            IdentifyTaskVO vo = toVO(task);
            vo.setResults(toResultVOs(results.stream()
                    .filter(r -> task.getId().equals(r.getTaskId()))
                    .collect(Collectors.toList())));
            records.add(vo);
        }
        return PageResult.of(records, total, page, query.getSafePageSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IdentifyTaskVO retry(Long taskId, Long userId, boolean admin) {
        IdentifyTask origin = requireAccessible(taskId, userId, admin);
        if (!IdentifyStatus.FAILED.getCode().equals(origin.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "只有识别失败的任务可以重试");
        }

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

        // 重试请求不带 simulateFail：失败原因若来自模拟注入，由用户重新提交时自行选择
        dispatch(retryTask.getId(), false);
        log.info("识别任务 {} 重试，新任务 ID={}", taskId, retryTask.getId());
        return getDetail(retryTask.getId(), userId, admin);
    }

    private void dispatch(Long taskId, boolean simulateFail) {
        if (!asyncEnabled) {
            taskRunner.run(taskId, simulateFail);
            return;
        }
        Runnable job = () -> {
            try {
                taskRunner.run(taskId, simulateFail);
            } catch (Exception e) {
                // runner 内部已把失败写回任务状态，这里只兜底日志，避免线程池静默吞异常
                log.error("异步执行识别任务 {} 失败：{}", taskId, e.getMessage(), e);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    getExecutor().submit(job);
                }
            });
        } else {
            getExecutor().submit(job);
        }
    }

    private ExecutorService getExecutor() {
        if (executor == null) {
            synchronized (this) {
                if (executor == null) {
                    executor = Executors.newFixedThreadPool(2, new ThreadFactory() {
                        private final AtomicInteger seq = new AtomicInteger(1);

                        @Override
                        public Thread newThread(Runnable r) {
                            Thread thread = new Thread(r, "identify-worker-" + seq.getAndIncrement());
                            thread.setDaemon(true);
                            return thread;
                        }
                    });
                }
            }
        }
        return executor;
    }

    @PreDestroy
    public void shutdown() {
        if (executor != null) {
            executor.shutdown();
        }
    }

    private IdentifyTask requireAccessible(Long taskId, Long userId, boolean admin) {
        IdentifyTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "识别任务不存在");
        }
        if (!admin && !task.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权查看他人的识别任务");
        }
        return task;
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
        IdentifyEngine engine = IdentifyEngine.fromCode(task.getEngine());
        vo.setEngineName(engine == null ? task.getEngine() : engine.getDisplayName());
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
        if (results == null || results.isEmpty()) {
            return Collections.emptyList();
        }
        List<IdentifyResultVO> vos = new ArrayList<>(results.size());
        for (IdentifyResult r : results) {
            IdentifyResultVO vo = new IdentifyResultVO();
            vo.setId(r.getId());
            vo.setRankNo(r.getRankNo());
            vo.setSpeciesId(r.getSpeciesId());
            vo.setSpeciesName(r.getSpeciesName());
            vo.setLatinName(r.getLatinName());
            vo.setScore(r.getScore());
            vo.setBboxJson(r.getBboxJson());
            vo.setIndividualCode(r.getIndividualCode());
            vos.add(vo);
        }
        return vos;
    }
}
