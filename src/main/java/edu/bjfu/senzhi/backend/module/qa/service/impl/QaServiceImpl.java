package edu.bjfu.senzhi.backend.module.qa.service.impl;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.module.audit.service.ApiRuntimeService;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.knowledge.entity.KgEntity;
import edu.bjfu.senzhi.backend.module.knowledge.mapper.KgEntityMapper;
import edu.bjfu.senzhi.backend.module.qa.dto.QaAskRequest;
import edu.bjfu.senzhi.backend.module.qa.entity.QaAnswerReference;
import edu.bjfu.senzhi.backend.module.qa.entity.QaChatMessage;
import edu.bjfu.senzhi.backend.module.qa.entity.QaChatSession;
import edu.bjfu.senzhi.backend.module.qa.mapper.QaAnswerReferenceMapper;
import edu.bjfu.senzhi.backend.module.qa.mapper.QaChatMessageMapper;
import edu.bjfu.senzhi.backend.module.qa.mapper.QaChatSessionMapper;
import edu.bjfu.senzhi.backend.module.qa.service.QaService;
import edu.bjfu.senzhi.backend.module.qa.vo.QaAnswerVO;
import edu.bjfu.senzhi.backend.module.qa.vo.QaMessageVO;
import edu.bjfu.senzhi.backend.module.qa.vo.QaSessionVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 知道问答实现（M3）。
 *
 * <p>实现方式为「知识条目关键词加权匹配 + 模板回答」：
 * 结果可复现、可追溯到具体知识条目，不会生成不存在的参考文献。
 * 返回体统一带 mock=true，前端必须展示"模拟/模板回答"标识。</p>
 */
@Service
public class QaServiceImpl implements QaService {

    /** 命中阈值：低于该分数视为未命中，返回知识范围提示。 */
    private static final int MATCH_THRESHOLD = 2;

    private final QaChatSessionMapper sessionMapper;
    private final QaChatMessageMapper messageMapper;
    private final QaAnswerReferenceMapper referenceMapper;
    private final KgEntityMapper kgEntityMapper;
    private final ApiRuntimeService apiRuntime;

    public QaServiceImpl(QaChatSessionMapper sessionMapper,
                         QaChatMessageMapper messageMapper,
                         QaAnswerReferenceMapper referenceMapper,
                         KgEntityMapper kgEntityMapper, ApiRuntimeService apiRuntime) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.referenceMapper = referenceMapper;
        this.kgEntityMapper = kgEntityMapper;
        this.apiRuntime = apiRuntime;
    }

    @Override
    @Transactional
    public QaAnswerVO ask(Long userId, QaAskRequest request) {
        if (request == null || request.getQuestion() == null || request.getQuestion().trim().isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "问题不能为空");
        }
        apiRuntime.requireMock("QA");
        String question = request.getQuestion().trim();

        // 1. 会话：为空则新建
        QaChatSession session;
        if (request.getSessionId() == null) {
            session = new QaChatSession();
            session.setUserId(userId);
            session.setTitle(question.length() > 20 ? question.substring(0, 20) : question);
            sessionMapper.insert(session);
        } else {
            session = sessionMapper.selectById(request.getSessionId());
            if (session == null || !userId.equals(session.getUserId())) {
                throw new BizException(ErrorCode.NOT_FOUND, "会话不存在或无权访问");
            }
            sessionMapper.touch(session.getId());
        }

        // 2. 保存用户消息
        QaChatMessage userMsg = new QaChatMessage();
        userMsg.setSessionId(session.getId());
        userMsg.setRole("USER");
        userMsg.setContent(question);
        messageMapper.insert(userMsg);

        // 3. 在知识条目中检索
        List<KgEntity> knowledge = kgEntityMapper.selectKnowledgeByTopic(null);
        KgEntity best = null;
        int bestScore = 0;
        for (KgEntity kb : knowledge) {
            int s = score(question, kb);
            if (s > bestScore) {
                bestScore = s;
                best = kb;
            }
        }

        // 4. 组织回答
        String answer;
        String mode;
        List<QaAnswerVO.Ref> refs = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();

        if (best != null && bestScore >= MATCH_THRESHOLD) {
            answer = best.getSummary();
            mode = "MATCHED";
            String url = best.getRefId() != null
                    ? "/species/" + best.getRefId()
                    : "/kg/entity/" + best.getId();
            refs.add(new QaAnswerVO.Ref("ENTITY", best.getId(), best.getName(), url));
        } else {
            mode = "NO_MATCH";
            answer = "抱歉，这个问题超出了我当前的知识范围。\n"
                    + "我可以回答：物种认识（形态、食性、生境）、影像采集（拍摄与录音规范）、"
                    + "观察记录（如何提交、审核规则）、平台操作（收藏、专家申请、隐私设置）。\n"
                    + "你可以换一种说法，或去图鉴检索，也可以转交专家人工解答。";
            suggestions.addAll(Arrays.asList(
                    "如何提交有效的野外观察记录？",
                    "银杏有什么特征？",
                    "怎么向专家提问？"));
        }

        // 5. 保存回答（mockFlag=1：模板回答，前端须标注）
        QaChatMessage answerMsg = new QaChatMessage();
        answerMsg.setSessionId(session.getId());
        answerMsg.setRole("ASSISTANT");
        answerMsg.setContent(answer);
        answerMsg.setAnswerMode(mode);
        answerMsg.setMockFlag(1);
        messageMapper.insert(answerMsg);

        // 6. 保存引用（refId 来自真实知识条目，不拼接）
        for (QaAnswerVO.Ref ref : refs) {
            QaAnswerReference entity = new QaAnswerReference();
            entity.setMessageId(answerMsg.getId());
            entity.setRefType(ref.getRefType());
            entity.setRefId(ref.getRefId());
            entity.setRefTitle(ref.getRefTitle());
            entity.setRefUrl(ref.getRefUrl());
            referenceMapper.insert(entity);
        }

        QaAnswerVO vo = new QaAnswerVO();
        vo.setSessionId(session.getId());
        vo.setUserMsgId(userMsg.getId());
        vo.setAnswerMsgId(answerMsg.getId());
        vo.setQuestion(question);
        vo.setAnswer(answer);
        vo.setAnswerMode(mode);
        vo.setMock(Boolean.TRUE);
        vo.setRefs(refs);
        vo.setSuggestions(suggestions);
        return vo;
    }

    /**
     * 打分：命中关键词按长度加权；与标准问法（name）的字符二元组重合度额外加分。
     */
    private int score(String question, KgEntity kb) {
        String q = question.replaceAll("\\s+", "");
        int s = 0;
        if (kb.getKeywords() != null) {
            for (String kw : kb.getKeywords().split("[,，]")) {
                String k = kw.trim();
                if (k.length() >= 2 && q.contains(k)) {
                    s += k.length();
                }
            }
        }
        if (kb.getName() != null) {
            String std = kb.getName().replaceAll("\\s+", "");
            int hit = 0;
            for (int i = 0; i + 2 <= std.length(); i++) {
                if (q.contains(std.substring(i, i + 2))) {
                    hit++;
                }
            }
            if (hit >= 3) {
                s += 2;
            }
        }
        return s;
    }

    @Override
    public List<QaSessionVO> listSessions(Long userId) {
        List<QaSessionVO> result = new ArrayList<>();
        for (QaChatSession s : sessionMapper.selectByUser(userId)) {
            QaSessionVO vo = new QaSessionVO();
            vo.setId(s.getId());
            vo.setTitle(s.getTitle());
            vo.setCreatedAt(s.getCreatedAt());
            vo.setUpdatedAt(s.getUpdatedAt());
            result.add(vo);
        }
        return result;
    }

    @Override
    public List<QaMessageVO> listMessages(Long userId, Long sessionId) {
        QaChatSession session = sessionMapper.selectById(sessionId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new BizException(ErrorCode.NOT_FOUND, "会话不存在或无权访问");
        }
        List<QaChatMessage> messages = messageMapper.selectBySession(sessionId);
        List<Long> ids = new ArrayList<>();
        for (QaChatMessage m : messages) {
            ids.add(m.getId());
        }
        List<QaAnswerReference> refs = ids.isEmpty()
                ? new ArrayList<>() : referenceMapper.selectByMessages(ids);

        List<QaMessageVO> result = new ArrayList<>();
        for (QaChatMessage m : messages) {
            QaMessageVO vo = new QaMessageVO();
            vo.setId(m.getId());
            vo.setRole(m.getRole());
            vo.setContent(m.getContent());
            vo.setAnswerMode(m.getAnswerMode());
            vo.setMock(m.getMockFlag() != null && m.getMockFlag() == 1);
            vo.setCreatedAt(m.getCreatedAt());
            for (QaAnswerReference r : refs) {
                if (r.getMessageId().equals(m.getId())) {
                    vo.getRefs().add(new QaAnswerVO.Ref(r.getRefType(), r.getRefId(),
                            r.getRefTitle(), r.getRefUrl()));
                }
            }
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional
    public void deleteSession(Long userId, Long sessionId) {
        QaChatSession session = sessionMapper.selectById(sessionId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new BizException(ErrorCode.NOT_FOUND, "会话不存在或无权访问");
        }
        sessionMapper.markDeleted(sessionId, userId);
        messageMapper.markDeleted(sessionId);
    }

    @Override
    @Transactional
    public QaAnswerVO transferToExpert(Long userId, Long messageId, String background) {
        QaChatMessage msg = messageMapper.selectById(messageId);
        if (msg == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "原回答不存在：" + messageId);
        }
        if (!"ASSISTANT".equals(msg.getRole())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "只能转接回答消息");
        }
        QaChatSession session = sessionMapper.selectById(msg.getSessionId());
        if (session == null || !userId.equals(session.getUserId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权转接他人的会话");
        }
        if (background == null || background.trim().length() < 5) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请补充至少 5 个字的观察背景");
        }

        // 记录转接意图；M6 的 ExpertQuestionCreateService 就绪后在此创建正式专家问题
        QaChatMessage transferMsg = new QaChatMessage();
        transferMsg.setSessionId(session.getId());
        transferMsg.setRole("TRANSFER");
        transferMsg.setContent("【转专家】补充背景：" + background.trim());
        transferMsg.setMockFlag(0);
        messageMapper.insert(transferMsg);

        QaAnswerVO vo = new QaAnswerVO();
        vo.setSessionId(session.getId());
        vo.setAnswerMsgId(transferMsg.getId());
        vo.setAnswer("已提交专家，专家答复会在此会话中给出。");
        vo.setAnswerMode("TRANSFER");
        vo.setMock(Boolean.FALSE);
        return vo;
    }
}
