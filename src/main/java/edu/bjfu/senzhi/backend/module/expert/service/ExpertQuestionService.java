package edu.bjfu.senzhi.backend.module.expert.service;

import edu.bjfu.senzhi.backend.common.api.*;
import edu.bjfu.senzhi.backend.common.exception.*;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.module.notification.service.NotificationService;
import edu.bjfu.senzhi.backend.module.expert.dto.*;
import edu.bjfu.senzhi.backend.module.expert.entity.*;
import edu.bjfu.senzhi.backend.module.expert.enums.*;
import edu.bjfu.senzhi.backend.module.expert.mapper.*;
import edu.bjfu.senzhi.backend.module.expert.vo.ExpertViews;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;
import java.util.stream.Collectors;
import static edu.bjfu.senzhi.backend.module.expert.service.ExpertAccess.*;
import static edu.bjfu.senzhi.backend.module.expert.enums.ExpertQuestionStatus.*;

@Service
public class ExpertQuestionService implements ExpertQuestionCreateService {
    public enum TurnAction { REQUEST, SUPPLEMENT, ANSWER, COMMENT }
    private final ExpertAccess access;
    private final ExpertEvidence evidence;
    private final ExpertSources sources;
    private final ExpertQuestionMapper questions;
    private final ExpertAssignmentMapper assignments;
    private final ExpertReplyMapper replies;
    private final ExpertProfileMapper profiles;
    private final NotificationService notices;
    private final TransactionTemplate archiveTransaction;

    ExpertQuestionService(ExpertAccess access, ExpertEvidence evidence, ExpertSources sources, ExpertQuestionMapper questions,
            ExpertAssignmentMapper assignments, ExpertReplyMapper replies, ExpertProfileMapper profiles,
            NotificationService notices, PlatformTransactionManager transactions) {
        this.access = access; this.evidence = evidence; this.sources = sources; this.questions = questions;
        this.assignments = assignments; this.replies = replies; this.profiles = profiles; this.notices = notices;
        archiveTransaction = new TransactionTemplate(transactions);
        archiveTransaction.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(ExpertRequests.Question request) {
        LoginUser actor = access.user();
        require(request.visibility != ExpertQuestionVisibility.PUBLIC, ErrorCode.BAD_REQUEST,
                "Publish a separate public version after the question is answered");
        if (request.observationId != null) { sources.observation(actor, request.observationId, request.observationUnitId); }
        if (request.chatMessageId != null || request.chatSessionId != null) {
            sources.originalQuestion(actor, request.chatSessionId, request.chatMessageId);
        }
        if (request.preferredExpertId != null) { access.eligibleExpert(profiles.selectById(request.preferredExpertId)); }
        List<Long> files = evidence.validate(request.fileIds, actor.getUserId(), false);
        ExpertQuestion row = draft(actor, request.title, request.body);
        row.setRequestedSpecialty(request.specialty == null || request.specialty.trim().isEmpty()
                ? null : text(request.specialty, 120));
        row.setRequestedExpertId(request.preferredExpertId);
        row.setObservationId(request.observationId);
        row.setChatMessageId(request.chatMessageId);
        try { changed(questions.insert(row)); }
        catch (DuplicateKeyException duplicate) { throw new BizException(ErrorCode.CONFLICT, "AI answer already transferred"); }
        evidence.bind(ExpertEvidence.QUESTION, row.getId(), files);
        access.audit(actor, "REQUESTER", "QUESTION", row.getId(), null, PENDING_ASSIGNMENT);
        return row.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createFromQa(Long requesterUserId, Long sessionId, Long answerMessageId, String background) {
        LoginUser actor = access.user();
        require(actor.getUserId().equals(requesterUserId), ErrorCode.FORBIDDEN, "Requester does not match the session");
        String context = text(background, 3000);
        require(context.length() >= 5, ErrorCode.BAD_REQUEST, "Provide at least five background characters");
        String original = text(sources.originalQuestion(actor, sessionId, answerMessageId), 8500);
        ExpertQuestion row = draft(actor, "AI question transfer", "Original question: " + original + "\n\nBackground: " + context);
        row.setChatMessageId(answerMessageId);
        try { changed(questions.insert(row)); }
        catch (DuplicateKeyException duplicate) {
            Long existing = questions.selectTransferredId(actor.getUserId(), answerMessageId);
            if (existing != null && questions.selectByIdForUpdate(existing) != null) { return existing; }
            throw new BizException(ErrorCode.CONFLICT, "The original transfer was archived");
        }
        access.audit(actor, "REQUESTER", "AI_TRANSFER", row.getId(), null, PENDING_ASSIGNMENT);
        return row.getId();
    }

    private ExpertQuestion draft(LoginUser actor, String title, String body) {
        ExpertQuestion row = new ExpertQuestion();
        row.setRequesterUserId(actor.getUserId());
        row.setTitle(text(title, 240));
        row.setBody(text(body, 12000));
        return row;
    }

    @Transactional(rollbackFor = Exception.class)
    public void assign(Long id, ExpertRequests.Assignment request) {
        LoginUser admin = access.administrator();
        ExpertProfile profile = found(profiles.selectByIdForUpdate(request.expertId));
        LoginUser specialist = access.eligibleExpert(profile);
        ExpertQuestion row = locked(id, request.version);
        require(!specialist.getUserId().equals(row.getRequesterUserId()), ErrorCode.CONFLICT, "Cannot assign an expert their own question");
        require(row.getStatus() == PENDING_ASSIGNMENT, ErrorCode.CONFLICT, "Question is not awaiting assignment");
        ExpertAssignment assignment = new ExpertAssignment();
        assignment.setQuestionId(id); assignment.setExpertId(profile.getId()); assignment.setAssignedByUserId(admin.getUserId());
        try { changed(assignments.insert(assignment)); }
        catch (DuplicateKeyException duplicate) { throw new BizException(ErrorCode.CONFLICT, "Question already assigned"); }
        advance(row, PENDING_ASSIGNMENT, PENDING_ACCEPTANCE);
        notify(specialist.getUserId(), id, "New expert assignment", "EXPERT_TASK");
        access.audit(admin, "ADMIN", "ASSIGN", id, PENDING_ASSIGNMENT, PENDING_ACCEPTANCE);
    }

    @Transactional(rollbackFor = Exception.class)
    public void respond(Long id, Long version, boolean accept, String reason) {
        LoginUser actor = access.user();
        ExpertProfile profile = access.expert(actor);
        ExpertQuestion row = found(questions.selectByIdForUpdate(id));
        ExpertAssignment current = assigned(row, profile, ExpertAssignmentStatus.OFFERED);
        version(row.getVersion(), version);
        ExpertQuestionStatus target = accept ? PROCESSING : PENDING_ASSIGNMENT;
        advance(row, PENDING_ACCEPTANCE, target);
        if (accept) { changed(assignments.accept(current.getId(), profile.getId())); }
        else {
            changed(assignments.decline(current.getId(), profile.getId(), text(reason, 1000)));
            notify(current.getAssignedByUserId(), id, "Expert assignment declined", "EXPERT_TASK");
        }
        access.audit(actor, "EXPERT", "RESPOND", id, PENDING_ACCEPTANCE, target);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long turn(Long id, ExpertRequests.Text request, TurnAction action) {
        LoginUser actor = access.user();
        ExpertQuestion row = found(questions.selectByIdForUpdate(id));
        boolean owner = actor.getUserId().equals(row.getRequesterUserId());
        ExpertAssignment current;
        if (action == TurnAction.SUPPLEMENT || (action == TurnAction.COMMENT && owner)) {
            require(owner, ErrorCode.NOT_FOUND, "Question unavailable");
            current = found(assignments.selectActive(id));
            require(current.getStatus() == ExpertAssignmentStatus.ACCEPTED, ErrorCode.CONFLICT, "Assignment not accepted");
        } else {
            current = assigned(row, access.expert(actor), ExpertAssignmentStatus.ACCEPTED);
        }
        version(row.getVersion(), request.version);
        ExpertQuestionStatus prior = action == TurnAction.SUPPLEMENT ? PENDING_SUPPLEMENT : PROCESSING;
        ExpertQuestionStatus next = action == TurnAction.REQUEST ? PENDING_SUPPLEMENT : action == TurnAction.ANSWER ? ANSWERED : PROCESSING;
        require(row.getStatus() == prior, ErrorCode.CONFLICT, "Question is in a different state");
        List<Long> files = evidence.validate(request.fileIds, actor.getUserId(), false);
        String body = request.text;
        if (action == TurnAction.SUPPLEMENT && (body == null || body.trim().isEmpty()) && !files.isEmpty()) {
            body = "Additional evidence attached.";
        }
        ExpertReply reply = new ExpertReply();
        reply.setQuestionId(id); reply.setAssignmentId(current.getId()); reply.setAuthorUserId(actor.getUserId());
        reply.setBody(text(body, 12000));
        reply.setReplyType(action == TurnAction.REQUEST ? ExpertReplyType.SUPPLEMENT_REQUEST
                : action == TurnAction.SUPPLEMENT ? ExpertReplyType.SUPPLEMENT
                : action == TurnAction.ANSWER ? ExpertReplyType.ANSWER : ExpertReplyType.COMMENT);
        if (action == TurnAction.COMMENT) { changed(questions.touch(id, prior, row.getVersion())); }
        else { advance(row, prior, next); }
        changed(replies.insert(reply));
        evidence.bind(ExpertEvidence.TURN, reply.getId(), files);
        if (action == TurnAction.SUPPLEMENT) {
            notify(access.eligibleExpert(profiles.selectById(current.getExpertId())).getUserId(), id, "Question evidence supplied", "EXPERT_TASK");
        } else if (action == TurnAction.REQUEST || action == TurnAction.ANSWER) {
            notify(row.getRequesterUserId(), id, action == TurnAction.ANSWER ? "Expert answer available" : "Question evidence requested",
                    action == TurnAction.ANSWER ? "EXPERT_REPLY" : "EXPERT_TASK");
        }
        access.audit(actor, owner ? "REQUESTER" : "EXPERT", action.name(), id, prior, next);
        return reply.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void close(Long id, Long version) {
        LoginUser actor = access.user();
        ExpertQuestion row = found(questions.selectByIdForUpdate(id));
        require(actor.getUserId().equals(row.getRequesterUserId()), ErrorCode.NOT_FOUND, "Question unavailable");
        version(row.getVersion(), version);
        require(row.getStatus() == ANSWERED, ErrorCode.CONFLICT, "An answer is required");
        ExpertAssignment current = found(assignments.selectActive(id));
        changed(questions.close(id, actor.getUserId(), version));
        changed(assignments.complete(current.getId(), id));
        access.audit(actor, "REQUESTER", "CLOSE", id, ANSWERED, CLOSED);
    }

    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id, ExpertRequests.Publication request) {
        LoginUser actor = access.user();
        ExpertQuestion row = found(questions.selectByIdForUpdate(id));
        require(actor.getUserId().equals(row.getRequesterUserId()), ErrorCode.NOT_FOUND, "Question unavailable");
        version(row.getVersion(), request.version);
        boolean visible = request.visibility == ExpertQuestionVisibility.PUBLIC;
        if (visible) {
            require(replies.selectHistory(id).stream().anyMatch(r -> r.getReplyType() == ExpertReplyType.ANSWER),
                    ErrorCode.CONFLICT, "An expert answer is required");
        }
        changed(questions.publish(id, actor.getUserId(), request.version, request.visibility,
                visible ? publicText(request.title, 240) : null, visible ? publicText(request.question, 4000) : null,
                visible ? publicText(request.answer, 4000) : null));
        access.audit(actor, "REQUESTER", "PUBLICATION", id, row.getVisibility(), request.visibility);
    }

    private String publicText(String input, int max) {
        String value = text(input, max);
        require(!value.contains("<") && !value.contains(">"), ErrorCode.BAD_REQUEST, "Provide reviewed plain text");
        return value;
    }

    @Transactional(rollbackFor = Exception.class)
    public void archive(Long id, Long version) {
        archiveItem(access.user(), id, version);
    }

    public BatchDeleteResult archiveBatch(ExpertRequests.ArchiveBatch batch) {
        LoginUser actor = access.user();
        BatchDeleteResult result = new BatchDeleteResult();
        for (ExpertRequests.ArchiveItem item : batch.items) {
            try {
                archiveTransaction.executeWithoutResult(tx -> archiveItem(actor, item.id, item.version));
                result.addSuccess();
            } catch (BizException rejected) {
                result.addFailure(item.id, null, rejected.getMessage());
            } catch (org.springframework.dao.DataAccessException failed) {
                result.addFailure(item.id, null, "The item could not be archived");
            }
        }
        return result;
    }

    private void archiveItem(LoginUser actor, Long id, Long version) {
        ExpertQuestion row = found(questions.selectByIdForUpdate(id));
        require(actor.getUserId().equals(row.getRequesterUserId()) || access.isAdmin(actor),
                ErrorCode.NOT_FOUND, "Question unavailable");
        version(row.getVersion(), version);
        changed(questions.archive(id, actor.getUserId(), version));
        access.audit(actor, access.isAdmin(actor) ? "ADMIN" : "REQUESTER", "ARCHIVE", id, CLOSED, "ARCHIVED");
    }

    @Transactional(readOnly = true)
    public ExpertViews.Question detail(Long id) {
        LoginUser actor = access.user();
        ExpertQuestion row = found(questions.selectById(id));
        boolean owner = actor.getUserId().equals(row.getRequesterUserId());
        boolean admin = access.isAdmin(actor);
        List<ExpertAssignment> history = assignments.selectHistory(id);
        boolean full = owner || admin;
        Long expertId = null;
        if (!full) {
            ExpertProfile profile = profiles.selectByUserId(actor.getUserId());
            require(profile != null && access.certifiedAccount(profile) != null,
                    ErrorCode.NOT_FOUND, "Question unavailable");
            expertId = profile.getId();
            final Long viewer = expertId;
            require(history.stream().anyMatch(a -> viewer.equals(a.getExpertId())
                    && a.getStatus() != ExpertAssignmentStatus.DECLINED), ErrorCode.NOT_FOUND, "Question unavailable");
            full = history.stream().anyMatch(a -> viewer.equals(a.getExpertId())
                    && (a.getStatus() == ExpertAssignmentStatus.ACCEPTED || a.getStatus() == ExpertAssignmentStatus.COMPLETED));
        }
        final Long viewer = expertId;
        List<ExpertViews.Assignment> offers = history.stream().filter(a -> owner || admin || viewer.equals(a.getExpertId()))
                .map(a -> new ExpertViews.Assignment(a, admin)).collect(Collectors.toList());
        List<ExpertViews.Turn> turns = full ? replies.selectHistory(id).stream().map(r -> new ExpertViews.Turn(r,
                evidence.visible(ExpertEvidence.TURN, r.getId(), r.getAuthorUserId(),
                        admin || actor.getUserId().equals(r.getAuthorUserId())))).collect(Collectors.toList()) : Collections.emptyList();
        return new ExpertViews.Question(row, full, owner, evidence.visible(ExpertEvidence.QUESTION, id,
                row.getRequesterUserId(), owner || admin), turns, offers);
    }

    @Transactional(readOnly = true)
    public PageResult<ExpertViews.Question> mine(ExpertQuestionQuery query) {
        Long owner = access.user().getUserId();
        return page(query, questions.countOwnerPage(owner, query), () -> summaries(questions.selectOwnerPage(owner, query)));
    }

    @Transactional(readOnly = true)
    public PageResult<ExpertViews.Question> adminPage(ExpertQuestionQuery query) {
        access.administrator();
        return page(query, questions.countAdminPage(query), () -> summaries(questions.selectAdminPage(query)));
    }

    @Transactional(readOnly = true)
    public PageResult<ExpertViews.Question> history(ExpertQuestionQuery query) {
        Long id = access.expert(access.user()).getId();
        return page(query, questions.countHistoryPage(id, query), () -> summaries(questions.selectHistoryPage(id, query)));
    }

    @Transactional(readOnly = true)
    public PageResult<ExpertWorkbenchRow> workbench(ExpertQuestionQuery query) {
        Long id = access.expert(access.user()).getId();
        return page(query, questions.countWorkbenchPage(id, query), () -> questions.selectWorkbenchPage(id, query));
    }

    @Transactional(readOnly = true)
    public PageResult<PublicExpertQuestionRow> published(ExpertQuestionQuery query) {
        return page(query, questions.countPublishedPage(query), () -> questions.selectPublishedPage(query));
    }

    public PublicExpertQuestionRow publishedDetail(Long id) { return found(questions.selectPublished(id)); }

    private List<ExpertViews.Question> summaries(List<ExpertQuestion> rows) {
        return rows.stream().map(row -> new ExpertViews.Question(row, true, false,
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList())).collect(Collectors.toList());
    }

    private ExpertQuestion locked(Long id, Long version) {
        ExpertQuestion row = found(questions.selectByIdForUpdate(id));
        version(row.getVersion(), version);
        return row;
    }

    private ExpertAssignment assigned(ExpertQuestion row, ExpertProfile profile, ExpertAssignmentStatus status) {
        ExpertAssignment current = assignments.selectActive(row.getId());
        require(current != null && profile.getId().equals(current.getExpertId()), ErrorCode.NOT_FOUND, "Question unavailable");
        require(current.getStatus() == status, ErrorCode.CONFLICT, "Assignment is in a different state");
        return current;
    }

    private void advance(ExpertQuestion row, ExpertQuestionStatus from, ExpertQuestionStatus to) {
        require(from == row.getStatus(), ErrorCode.CONFLICT, "Question is in a different state");
        changed(questions.updateStatus(row.getId(), from, to, row.getVersion()));
    }

    private void notify(Long user, Long id, String title, String type) {
        notices.send(user, type, title, title, ExpertEvidence.QUESTION, id, null);
    }
}
