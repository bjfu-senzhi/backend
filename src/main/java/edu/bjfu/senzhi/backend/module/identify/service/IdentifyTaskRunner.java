package edu.bjfu.senzhi.backend.module.identify.service;

import edu.bjfu.senzhi.backend.module.identify.engine.MockRecognitionEngine;
import edu.bjfu.senzhi.backend.module.identify.engine.RecognitionCandidate;
import edu.bjfu.senzhi.backend.module.identify.engine.RecognitionException;
import edu.bjfu.senzhi.backend.module.identify.engine.RecognitionRequest;
import edu.bjfu.senzhi.backend.module.identify.entity.IdentifyResult;
import edu.bjfu.senzhi.backend.module.identify.entity.IdentifyTask;
import edu.bjfu.senzhi.backend.module.identify.enums.IdentifyStatus;
import edu.bjfu.senzhi.backend.module.identify.mapper.IdentifyResultMapper;
import edu.bjfu.senzhi.backend.module.identify.mapper.IdentifyTaskMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 识别任务执行器：把一条 PENDING 任务推到 SUCCESS 或 FAILED。
 *
 * <p>为什么单独写一个类？因为 {@code create()} 里直接调用自己的方法，
 * Spring 的事务代理不会生效（自调用问题）；拆成另一个 Bean 再调用，事务才管用。</p>
 */
@Component
public class IdentifyTaskRunner {

    private final IdentifyTaskMapper taskMapper;
    private final IdentifyResultMapper resultMapper;
    private final MockRecognitionEngine engine;

    public IdentifyTaskRunner(IdentifyTaskMapper taskMapper,
                              IdentifyResultMapper resultMapper,
                              MockRecognitionEngine engine) {
        this.taskMapper = taskMapper;
        this.resultMapper = resultMapper;
        this.engine = engine;
    }

    /**
     * 执行识别。
     *
     * @param simulateFail 演示用失败注入，只在模拟引擎里生效
     */
    @Transactional(rollbackFor = Exception.class)
    public void run(Long taskId, boolean simulateFail) {
        IdentifyTask task = taskMapper.selectById(taskId);
        if (task == null || !IdentifyStatus.PENDING.getCode().equals(task.getStatus())) {
            return; // 任务不存在或已被执行过，避免重复跑
        }
        // 条件更新：只有 PENDING 才能改成 PROCESSING，返回值 0 表示被别的线程抢先了
        if (taskMapper.markProcessing(taskId, LocalDateTime.now()) == 0) {
            return;
        }

        try {
            RecognitionRequest request = new RecognitionRequest(
                    task.getFileId(), task.getIdentifyType(), task.getTargetCount(), simulateFail);
            List<RecognitionCandidate> candidates = engine.recognize(request);
            if (candidates.isEmpty()) {
                throw new RecognitionException("未识别到有效目标，请更换清晰的照片或录音后重试");
            }
            resultMapper.batchInsert(toRows(taskId, candidates));
            taskMapper.markFinished(taskId, IdentifyStatus.SUCCESS.getCode(),
                    LocalDateTime.now(), null, true);
        } catch (Exception e) {
            // 失败时把原因写回任务，前端能看到“为什么失败”
            String message = e.getMessage() == null ? "识别失败" : e.getMessage();
            if (message.length() > 500) {
                message = message.substring(0, 500);
            }
            taskMapper.markFinished(taskId, IdentifyStatus.FAILED.getCode(),
                    LocalDateTime.now(), message, true);
        }
    }

    /** 把引擎返回的候选转成数据库行，rank_no 就是列表里的第几名。 */
    private List<IdentifyResult> toRows(Long taskId, List<RecognitionCandidate> candidates) {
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
}
