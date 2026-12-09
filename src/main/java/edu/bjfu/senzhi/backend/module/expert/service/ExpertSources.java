package edu.bjfu.senzhi.backend.module.expert.service;

import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.module.fieldexec.service.ObservationService;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.ObservationVO;
import edu.bjfu.senzhi.backend.module.identify.service.IdentifyService;
import edu.bjfu.senzhi.backend.module.identify.vo.IdentifyTaskVO;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessService;
import edu.bjfu.senzhi.backend.module.qa.service.QaService;
import edu.bjfu.senzhi.backend.module.qa.vo.QaMessageVO;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import static edu.bjfu.senzhi.backend.module.expert.service.ExpertAccess.*;

@Component
class ExpertSources {
    private final ObjectProvider<QaService> qa;
    private final ObservationService observations;
    private final OrgAccessService organizations;
    private final IdentifyService identification;

    ExpertSources(ObjectProvider<QaService> qa, ObservationService observations, OrgAccessService organizations,
                  IdentifyService identification) {
        this.qa = qa; this.observations = observations; this.organizations = organizations; this.identification = identification;
    }

    String originalQuestion(LoginUser owner, Long session, Long answer) {
        require(session != null && answer != null, ErrorCode.BAD_REQUEST, "Provide session and answer IDs together");
        List<QaMessageVO> messages = qa.getObject().listMessages(owner.getUserId(), session);
        String previousQuestion = null;
        for (QaMessageVO message : messages) {
            if ("USER".equals(message.getRole())) { previousQuestion = message.getContent(); }
            if (answer.equals(message.getId())) {
                require("ASSISTANT".equals(message.getRole()) && previousQuestion != null,
                        ErrorCode.BAD_REQUEST, "Select a complete AI answer");
                return previousQuestion;
            }
        }
        throw new edu.bjfu.senzhi.backend.common.exception.BizException(ErrorCode.NOT_FOUND, "AI answer unavailable");
    }

    ObservationVO observation(LoginUser owner, Long id, Long unit) {
        require(unit != null && organizations.resolve(owner).canReadOrg(unit), ErrorCode.FORBIDDEN,
                "A permitted observation unit is required");
        ObservationVO row = found(observations.detail(id, unit, false));
        require(owner.getUserId().equals(row.getExecutorId()), ErrorCode.NOT_FOUND, "Observation unavailable");
        require("SUBMITTED".equals(row.getStatus()) || "APPROVED".equals(row.getStatus()), ErrorCode.CONFLICT,
                "Observation is not eligible");
        return row;
    }

    IdentifyTaskVO identification(LoginUser owner, Long taskId, Long resultId) {
        require(taskId != null, ErrorCode.BAD_REQUEST, "Identify task ID is required");
        IdentifyTaskVO task = found(identification.getDetail(taskId, owner.getUserId(), false));
        require(owner.getUserId().equals(task.getUserId()) && taskId.equals(task.getId()) && "SUCCESS".equals(task.getStatus())
                && task.getResults() != null && task.getResults().stream().anyMatch(r -> resultId.equals(r.getId())),
                ErrorCode.NOT_FOUND, "Identification result unavailable");
        return task;
    }
}
