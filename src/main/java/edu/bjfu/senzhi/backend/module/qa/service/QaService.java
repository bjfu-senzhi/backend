package edu.bjfu.senzhi.backend.module.qa.service;

import edu.bjfu.senzhi.backend.module.qa.dto.QaAskRequest;
import edu.bjfu.senzhi.backend.module.qa.vo.QaAnswerVO;
import edu.bjfu.senzhi.backend.module.qa.vo.QaMessageVO;
import edu.bjfu.senzhi.backend.module.qa.vo.QaSessionVO;

import java.util.List;

/**
 * 知道问答服务（M3）。
 */
public interface QaService {

    /** 提问：命中知识库返回模板答案并记录引用；未命中提示范围并给出建议。 */
    QaAnswerVO ask(Long userId, QaAskRequest request);

    /** 我的会话列表。 */
    List<QaSessionVO> listSessions(Long userId);

    /** 某会话的历史消息（含引用）。 */
    List<QaMessageVO> listMessages(Long userId, Long sessionId);

    /** 删除会话（逻辑删除，连同消息）。 */
    void deleteSession(Long userId, Long sessionId);

    /**
     * 转人工：记录转接意图并保留原智能回答。
     * M6 的 ExpertQuestionCreateService 就绪后在此调用，生成正式专家问题。
     */
    QaAnswerVO transferToExpert(Long userId, Long messageId, String background);
}
