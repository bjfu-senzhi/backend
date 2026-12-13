package edu.bjfu.senzhi.backend.module.identify.service;

import edu.bjfu.senzhi.backend.module.identify.engine.MockRecognitionEngine;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.module.audit.service.ApiRuntimeService;
import edu.bjfu.senzhi.backend.module.audit.service.ApiCallAuditService;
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
    private final ApiRuntimeService apiRuntime;
    private final ApiCallAuditService callAudit;

    public IdentifyTaskRunner(IdentifyTaskMapper taskMapper,
                              IdentifyResultMapper resultMapper,
                              MockRecognitionEngine engine, ApiRuntimeService apiRuntime, ApiCallAuditService callAudit) {
        this.taskMapper = taskMapper;
        this.resultMapper = resultMapper;
        this.engine = engine;
        this.apiRuntime = apiRuntime;
        this.callAudit = callAudit;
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

        String type = "AUDIO".equals(task.getIdentifyType()) ? "AUDIO" : "IDENTIFY";
        try {
            apiRuntime.requireMock(type);
            RecognitionRequest request = new RecognitionRequest(
                    task.getFileId(), task.getIdentifyType(), task.getTargetCount(), simulateFail);
            List<RecognitionCandidate> candidates = engine.recognize(request);
            if (candidates.isEmpty()) {
                throw new RecognitionException("未识别到有效目标，请更换清晰的照片或录音后重试");
            }
            resultMapper.batchInsert(toRows(taskId, candidates));
            taskMapper.markFinished(taskId, IdentifyStatus.SUCCESS.getCode(),
                    LocalDateTime.now(), null, true);
            callAudit.recognitionResult(type, taskId, true, false);
        } catch (BizException e) {
            // 配置停用或 REAL 未接入：不执行模拟引擎。
            taskMapper.markFinished(taskId, IdentifyStatus.FAILED.getCode(),
                    LocalDateTime.now(), "接口配置不可用，请管理员检查启用状态及调用模式", true);
            callAudit.recognitionResult(type, taskId, false, true);
        } catch (RecognitionException e) {
            // 现有模拟引擎的受控错误；不把数据库异常或任意外部报文写入任务。
            taskMapper.markFinished(taskId, IdentifyStatus.FAILED.getCode(),
                    LocalDateTime.now(), "模拟识别失败，请检查输入或重试", true);
            callAudit.recognitionResult(type, taskId, false, false);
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
