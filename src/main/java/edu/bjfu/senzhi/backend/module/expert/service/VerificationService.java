package edu.bjfu.senzhi.backend.module.expert.service;

import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.*;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.audit.service.BizHistoryService;
import edu.bjfu.senzhi.backend.module.audit.service.HistoryReason;
import edu.bjfu.senzhi.backend.module.identify.vo.IdentifyTaskVO;
import edu.bjfu.senzhi.backend.module.identify.vo.IdentifyResultVO;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.ObservationVO;
import edu.bjfu.senzhi.backend.module.notification.service.NotificationService;
import edu.bjfu.senzhi.backend.module.species.service.SpeciesReadService;
import edu.bjfu.senzhi.backend.module.species.vo.SpeciesBriefVO;
import edu.bjfu.senzhi.backend.module.expert.dto.*;
import edu.bjfu.senzhi.backend.module.expert.entity.*;
import edu.bjfu.senzhi.backend.module.expert.enums.VerificationConclusion;
import edu.bjfu.senzhi.backend.module.expert.enums.VerificationRequestStatus;
import edu.bjfu.senzhi.backend.module.expert.mapper.*;
import edu.bjfu.senzhi.backend.module.expert.vo.ExpertViews;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;
import static edu.bjfu.senzhi.backend.module.expert.service.ExpertAccess.*;
import static edu.bjfu.senzhi.backend.module.expert.enums.VerificationRequestStatus.*;

@Service
public class VerificationService implements ExpertVerificationReadService {
    private final ExpertAccess access;
    private final ExpertEvidence evidence;
    private final ExpertSources sources;
    private final VerificationRequestMapper requests;
    private final VerificationMapper rounds;
    private final ExpertProfileMapper profiles;
    private final SpeciesReadService species;
    private final NotificationService notices;
    private final BizHistoryService history;

    VerificationService(ExpertAccess access, ExpertEvidence evidence, ExpertSources sources, VerificationRequestMapper requests,
            VerificationMapper rounds, ExpertProfileMapper profiles, SpeciesReadService species, NotificationService notices, BizHistoryService history) {
        this.access = access; this.evidence = evidence; this.sources = sources; this.requests = requests; this.rounds = rounds;
        this.profiles = profiles; this.species = species; this.notices = notices; this.history = history;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(ExpertRequests.VerificationRequest command) {
        LoginUser actor = access.user();
        require((command.identifyResultId != null) ^ (command.observationId != null),
                ErrorCode.BAD_REQUEST, "Select exactly one source");
        VerificationRequest row = new VerificationRequest();
        if (command.identifyResultId != null) {
            require(command.observationUnitId == null, ErrorCode.BAD_REQUEST, "Observation scope does not apply");
            IdentifyTaskVO task = sources.identification(actor, command.identifyTaskId, command.identifyResultId);
            row.setIdentifyTaskId(task.getId()); row.setVerificationKind(task.getIdentifyType());
        } else {
            require(command.identifyTaskId == null, ErrorCode.BAD_REQUEST, "Identification task does not apply");
            sources.observation(actor, command.observationId, command.observationUnitId);
        }
        List<Long> files = evidence.validate(command.fileIds, actor.getUserId(), false);
        row.setRequesterUserId(actor.getUserId()); row.setRequestNote(text(command.note, 12000));
        row.setIdentifyResultId(command.identifyResultId); row.setObservationId(command.observationId);
        try { changed(requests.insertWithSource(row)); }
        catch (DuplicateKeyException duplicate) { throw new BizException(ErrorCode.CONFLICT, "An open review already exists"); }
        evidence.bind(ExpertEvidence.REVIEW, row.getId(), files);
        access.audit(actor, "REQUESTER", "VERIFICATION_CREATE", row.getId(), null, PENDING_REVIEW);
        return row.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void assign(Long id, ExpertRequests.Assignment command) {
        LoginUser admin = access.administrator();
        ExpertProfile profile = found(profiles.selectByIdForUpdate(command.expertId));
        LoginUser expert = access.eligibleExpert(profile);
        VerificationRequest row = found(requests.selectByIdForUpdate(id));
        require(!expert.getUserId().equals(row.getRequesterUserId()), ErrorCode.CONFLICT, "Cannot assign an expert their own review");
        version(row.getVersion(), command.version);
        changed(requests.assign(id, profile.getId(), command.version));
        notify(expert.getUserId(), id, "New verification assignment");
        access.audit(admin, "ADMIN", "VERIFICATION_ASSIGN", id, row.getAssignedExpertId(), profile.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public Long submit(Long id, ExpertRequests.Conclusion command) {
        LoginUser actor = access.user();
        ExpertProfile expert = access.expert(actor);
        VerificationRequest row = found(requests.selectByIdForUpdate(id));
        require(expert.getId().equals(row.getAssignedExpertId()), ErrorCode.NOT_FOUND, "Review unavailable");
        version(row.getVersion(), command.version);
        require(row.getStatus() == PENDING_REVIEW, ErrorCode.CONFLICT, "Review is not pending");
        VerificationRequest provenance = found(requests.selectProvenance(id));
        boolean confirmed = command.conclusion == VerificationConclusion.CONFIRMED;
        boolean nonSpecies = "DRONE_COUNT".equals(provenance.getVerificationKind())
                || "INDIVIDUAL".equals(provenance.getVerificationKind());
        require(confirmed || command.speciesId == null, ErrorCode.BAD_REQUEST, "Only confirmation accepts a species");
        require(!confirmed || nonSpecies || command.speciesId != null, ErrorCode.BAD_REQUEST, "Confirmed species is required");
        if (command.speciesId != null) {
            SpeciesBriefVO match = species.getBrief(command.speciesId);
            require(match != null && Integer.valueOf(1).equals(match.getStatus()), ErrorCode.BAD_REQUEST, "Species is unavailable");
        }
        Verification previous = rounds.selectLatest(id);
        Verification round = new Verification();
        round.setRequestId(id); round.setExpertId(expert.getId()); round.setRoundNo(previous == null ? 1L : previous.getRoundNo() + 1);
        round.setConclusion(command.conclusion); round.setConfirmedSpeciesId(command.speciesId);
        round.setOpinion(text(command.opinion, 12000));
        VerificationRequestStatus next = command.conclusion == VerificationConclusion.NEEDS_SUPPLEMENT
                ? PENDING_SUPPLEMENT : COMPLETED;
        changed(rounds.insert(round));
        changed(requests.updateStatus(id, PENDING_REVIEW, next, command.version));
        history.record("VERIFICATION", id, PENDING_REVIEW.name(), next.name(),
                actor.isSuperAdmin() && !actor.getRoles().contains("EXPERT") ? RoleCode.SUPER_ADMIN : RoleCode.EXPERT,
                null, null, next == COMPLETED ? HistoryReason.COMPLETE : HistoryReason.RETURN_FOR_SUPPLEMENT);
        notify(row.getRequesterUserId(), id, next == COMPLETED ? "Verification decision available" : "Verification evidence requested");
        access.audit(actor, "EXPERT", "VERIFICATION_DECISION", id, PENDING_REVIEW, next);
        return round.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void supplement(Long id, ExpertRequests.Text command) {
        LoginUser actor = access.user();
        VerificationRequest row = found(requests.selectByIdForUpdate(id));
        require(actor.getUserId().equals(row.getRequesterUserId()), ErrorCode.NOT_FOUND, "Review unavailable");
        version(row.getVersion(), command.version);
        require(row.getStatus() == PENDING_SUPPLEMENT, ErrorCode.CONFLICT, "Review does not request evidence");
        Verification round = found(rounds.selectLatest(id));
        List<Long> files = evidence.validate(command.fileIds, actor.getUserId(), false);
        String content = command.text;
        if ((content == null || content.trim().isEmpty()) && !files.isEmpty()) { content = "Additional evidence attached."; }
        changed(rounds.recordSupplement(round.getId(), id, actor.getUserId(), command.version, text(content, 12000)));
        evidence.bind(ExpertEvidence.SUPPLEMENT, round.getId(), files);
        changed(requests.updateStatus(id, PENDING_SUPPLEMENT, PENDING_REVIEW, command.version));
        notify(access.eligibleExpert(profiles.selectById(row.getAssignedExpertId())).getUserId(), id, "Verification evidence supplied");
        access.audit(actor, "REQUESTER", "VERIFICATION_SUPPLEMENT", id, PENDING_SUPPLEMENT, PENDING_REVIEW);
    }

    @Transactional(readOnly = true)
    public ExpertViews.Review detail(Long id) {
        LoginUser actor = access.user();
        VerificationRequest row = found(requests.selectById(id));
        require(canRead(row, actor), ErrorCode.NOT_FOUND, "Review unavailable");
        return detail(row, actor);
    }

    @Transactional(readOnly = true)
    public PageResult<ExpertViews.Review> mine(ExpertReviewQuery query) {
        return scoped(query, access.user().getUserId(), null);
    }

    @Transactional(readOnly = true)
    public PageResult<ExpertViews.Review> workbench(ExpertReviewQuery query) {
        if (query.getVerificationStatus() == null) { query.setVerificationStatus(PENDING_REVIEW); }
        return scoped(query, null, access.expert(access.user()).getId());
    }

    @Transactional(readOnly = true)
    public PageResult<ExpertViews.Review> adminPage(ExpertReviewQuery query) {
        access.administrator();
        return scoped(query, null, null);
    }

    private PageResult<ExpertViews.Review> scoped(ExpertReviewQuery query, Long owner, Long expert) {
        return page(query, requests.countScopedPage(query, owner, expert),
                () -> requests.selectScopedPage(query, owner, expert).stream().map(row ->
                        new ExpertViews.Review(row, Collections.emptyList(), Collections.emptyList())).collect(Collectors.toList()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpertViews.Review> forIdentification(Long resultId) {
        LoginUser actor = access.user();
        return visible(requests.selectByIdentifyResult(resultId), actor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpertViews.Review> forObservation(Long observationId) {
        LoginUser actor = access.user();
        return visible(requests.selectByObservation(observationId), actor);
    }

    @Transactional(readOnly = true)
    public ExpertViews.Source originalSource(Long id, Long taskId, Long unitId) {
        LoginUser owner = access.user();
        VerificationRequest row = found(requests.selectProvenance(id));
        require(owner.getUserId().equals(row.getRequesterUserId()), ErrorCode.NOT_FOUND, "Source unavailable");
        if (row.getObservationId() != null) {
            ObservationVO source = sources.observation(owner, row.getObservationId(), unitId);
            return new ExpertViews.Source(source.getId(), null, "OBSERVATION", source.getSpeciesId(),
                    source.getTentativeSpecies(), null, null, null);
        }
        Long resolvedTask = row.getIdentifyTaskId() == null ? taskId : row.getIdentifyTaskId();
        IdentifyTaskVO source = sources.identification(owner, resolvedTask, row.getIdentifyResultId());
        IdentifyResultVO result = source.getResults().stream().filter(r -> row.getIdentifyResultId().equals(r.getId())).findFirst().get();
        return new ExpertViews.Source(result.getId(), source.getId(), source.getIdentifyType(), result.getSpeciesId(),
                result.getSpeciesName(), result.getScore(), source.getMockFlag(), source.getTargetCount());
    }

    private boolean canRead(VerificationRequest row, LoginUser actor) {
        if (actor.getUserId().equals(row.getRequesterUserId()) || access.isAdmin(actor)) { return true; }
        ExpertProfile expert = profiles.selectByUserId(actor.getUserId());
        return expert != null && expert.getId().equals(row.getAssignedExpertId()) && access.certifiedAccount(expert) != null;
    }

    private List<ExpertViews.Review> visible(List<VerificationRequest> rows, LoginUser actor) {
        return rows.stream().filter(row -> canRead(row, actor)).map(row -> detail(row, actor)).collect(Collectors.toList());
    }

    private ExpertViews.Review detail(VerificationRequest row, LoginUser actor) {
        boolean maySeeFiles = access.isAdmin(actor) || actor.getUserId().equals(row.getRequesterUserId());
        List<ExpertViews.Round> history = rounds.selectHistory(row.getId()).stream().map(r -> new ExpertViews.Round(r,
                evidence.visible(ExpertEvidence.SUPPLEMENT, r.getId(), r.getSupplementedByUserId(), maySeeFiles)))
                .collect(Collectors.toList());
        return new ExpertViews.Review(row, evidence.visible(ExpertEvidence.REVIEW, row.getId(), row.getRequesterUserId(), maySeeFiles),
                history);
    }

    private void notify(Long user, Long id, String title) {
        notices.send(user, "EXPERT_TASK", title, title, ExpertEvidence.REVIEW, id, null);
    }
}
