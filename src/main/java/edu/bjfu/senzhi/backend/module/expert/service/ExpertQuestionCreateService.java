package edu.bjfu.senzhi.backend.module.expert.service;

/** M3 calls this using the authenticated requester and the original answer in the known session. */
public interface ExpertQuestionCreateService {
    Long createFromQa(Long requesterUserId, Long sessionId, Long answerMessageId, String background);
}
