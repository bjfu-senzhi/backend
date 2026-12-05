package edu.bjfu.senzhi.backend.module.identify.engine;

import java.util.List;

/**
 * 识别引擎抽象。
 *
 * <p>MOCK 与 REMOTE 两套实现共用同一接口，任务表 engine 字段决定实际调用哪一个；
 * 模拟实现必须让 isMock() 返回 true，调用方据此写 mock_flag。</p>
 */
public interface RecognitionEngine {

    /** 引擎编码，见 IdentifyEngine。 */
    String getCode();

    /** 是否为模拟引擎。 */
    boolean isMock();

    /**
     * 执行识别。返回的候选按置信度降序排列，允许返回空列表（由调用方判定为“未识别到目标”）。
     *
     * @throws RecognitionException 引擎不可用或输入不合法时抛出，调用方会记录失败原因
     */
    List<RecognitionCandidate> recognize(RecognitionRequest request) throws RecognitionException;
}
