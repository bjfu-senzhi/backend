package edu.bjfu.senzhi.backend.module.identify.service;

import edu.bjfu.senzhi.backend.module.identify.engine.RecognitionCandidate;
import edu.bjfu.senzhi.backend.module.identify.engine.RecognitionEngine;
import edu.bjfu.senzhi.backend.module.identify.engine.RecognitionException;
import edu.bjfu.senzhi.backend.module.identify.engine.RecognitionRequest;
import edu.bjfu.senzhi.backend.module.identify.entity.IdentifyResult;
import edu.bjfu.senzhi.backend.module.identify.entity.IdentifyTask;
import edu.bjfu.senzhi.backend.module.identify.enums.IdentifyStatus;
import edu.bjfu.senzhi.backend.module.identify.mapper.IdentifyResultMapper;
import edu.bjfu.senzhi.backend.module.identify.mapper.IdentifyTaskMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 识别任务执行器：负责 PENDING → PROCESSING → SUCCESS / FAILED 的状态流转与候选结果落库。
 *
 * <p>独立成 Bean 而不是塞进 IdentifyServiceImpl，是为了让异步执行时
 * 能在新事务中重新读取任务（自调用会使 @Transactional 失效）。</p>
 */
@Component
public class IdentifyTaskRunner {

    private static final Logger log = LoggerFactory.getLogger(IdentifyTaskRunner.class);

    /** 失败原因摘要上限，避免把堆栈写进 error_msg。 */
    private static final int ERROR_MSG_MAX_LENGTH = 500;

    private final IdentifyTaskMapper taskMapper;
    private final IdentifyResultMapper resultMapper;
    private final Map<String, RecognitionEngine> engines = new HashMap<>();

    public IdentifyTaskRunner(IdentifyTaskMapper taskMapper,
                              IdentifyResultMapper resultMapper,
                              List<RecognitionEngine> engineList) {
        this.taskMapper = taskMapper;
        this.resultMapper = resultMapper;
        if (engineList != null) {
            for (RecognitionEngine engine : engineList) {
                engines.put(engine.getCode(), engine);
            }
        }
    }

    /**
     * 执行任务。已不是 PENDING 状态的任务会被直接跳过（幂等）。
     *
     * @param simulateFail 演示用失败注入，仅对 MOCK 引擎生效
     */
    @Transactional(rollbackFor = Exception.class)
    public void run(Long taskId, boolean simulateFail) {
        IdentifyTask task = taskMapper.selectById(taskId);
        if (task == null) {
            log.warn("识别任务 {} 不存在或已删除，跳过执行", taskId);
            return;
        }
        if (!IdentifyStatus.PENDING.getCode().equals(task.getStatus())) {
            log.info("识别任务 {} 当前状态为 {}，跳过重复执行", taskId, task.getStatus());
            return;
        }

        RecognitionEngine engine = engines.get(task.getEngine());
        LocalDateTime startedAt = LocalDateTime.now();
        // 条件更新抢占任务：并发或重复调度时只有一个执行者能从 PENDING 进入 PROCESSING
        if (taskMapper.markProcessing(taskId, startedAt) == 0) {
            log.info("识别任务 {} 已被其他线程抢占，跳过本次执行", taskId);
            return;
        }

        if (engine == null) {
            taskMapper.markFinished(taskId, IdentifyStatus.FAILED.getCode(), LocalDateTime.now(),
                    "未配置识别引擎：" + task.getEngine(), null);
            return;
        }

        try {
            RecognitionRequest request = new RecognitionRequest(
                    task.getFileId(), task.getIdentifyType(), task.getTargetCount(), simulateFail);
            List<RecognitionCandidate> candidates = engine.recognize(request);
            if (candidates == null || candidates.isEmpty()) {
                throw new RecognitionException("未识别到有效目标，请更换清晰的照片或录音后重试");
            }
            resultMapper.batchInsert(toResultRows(taskId, candidates));
            taskMapper.markFinished(taskId, IdentifyStatus.SUCCESS.getCode(), LocalDateTime.now(),
                    null, engine.isMock());
            log.info("识别任务 {} 执行成功，引擎={}，候选数={}", taskId, engine.getCode(), candidates.size());
        } catch (Exception e) {
            // 失败不影响任务行本身：记录状态与原因，候选结果不落库
            log.error("识别任务 {} 执行失败：{}", taskId, e.getMessage(), e);
            taskMapper.markFinished(taskId, IdentifyStatus.FAILED.getCode(), LocalDateTime.now(),
                    briefMessage(e), engine.isMock());
        }
    }

    private List<IdentifyResult> toResultRows(Long taskId, List<RecognitionCandidate> candidates) {
        List<IdentifyResult> rows = new ArrayList<>(candidates.size());
        for (int i = 0; i < candidates.size(); i++) {
            RecognitionCandidate candidate = candidates.get(i);
            IdentifyResult row = new IdentifyResult();
            row.setTaskId(taskId);
            row.setRankNo(i + 1);
            row.setSpeciesId(candidate.getSpeciesId());
            row.setSpeciesName(candidate.getSpeciesName());
            row.setLatinName(candidate.getLatinName());
            row.setScore(candidate.getScore());
            row.setBboxJson(candidate.getBboxJson());
            row.setIndividualCode(candidate.getIndividualCode());
            row.setExtraJson(candidate.getExtraJson());
            rows.add(row);
        }
        return rows;
    }

    private String briefMessage(Exception e) {
        String message = e.getMessage();
        if (message == null || message.trim().isEmpty()) {
            message = e.getClass().getSimpleName();
        }
        return message.length() > ERROR_MSG_MAX_LENGTH ? message.substring(0, ERROR_MSG_MAX_LENGTH) : message;
    }
}
