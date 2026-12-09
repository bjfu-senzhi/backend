package edu.bjfu.senzhi.backend.module.expert.service;

import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.*;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.auth.service.UserQueryService;
import edu.bjfu.senzhi.backend.module.notification.service.NotificationService;
import edu.bjfu.senzhi.backend.module.expert.dto.ExpertRequests;
import edu.bjfu.senzhi.backend.module.expert.dto.ExpertReviewQuery;
import edu.bjfu.senzhi.backend.module.expert.entity.*;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertApplicationStatus;
import edu.bjfu.senzhi.backend.module.expert.mapper.*;
import edu.bjfu.senzhi.backend.module.expert.vo.ExpertViews;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;
import static edu.bjfu.senzhi.backend.module.expert.service.ExpertAccess.*;

@Service
public class ExpertCertificationService {
    private final ExpertAccess access;
    private final ExpertEvidence evidence;
    private final ExpertProfileMapper profiles;
    private final ExpertApplicationMapper applications;
    private final ObjectProvider<ExpertRoleGrant> grants;
    private final UserQueryService users;
    private final NotificationService notices;

    ExpertCertificationService(ExpertAccess access, ExpertEvidence evidence, ExpertProfileMapper profiles,
            ExpertApplicationMapper applications, ObjectProvider<ExpertRoleGrant> grants,
            UserQueryService users, NotificationService notices) {
        this.access = access; this.evidence = evidence; this.profiles = profiles; this.applications = applications;
        this.grants = grants; this.users = users; this.notices = notices;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long apply(ExpertRequests.Application request) {
        LoginUser actor = access.user();
        List<Long> files = evidence.validate(request.fileIds, actor.getUserId(), true);
        ExpertProfile profile = profiles.selectByUserId(actor.getUserId());
        if (profile == null) {
            profile = new ExpertProfile();
            profile.setUserId(actor.getUserId());
            try { changed(profiles.insert(profile)); }
            catch (DuplicateKeyException conflict) { throw new BizException(ErrorCode.CONFLICT, "Profile already exists"); }
        }
        Long profileId = found(profiles.selectByIdForUpdate(profile.getId())).getId();
        require(applications.selectPending(profileId) == null, ErrorCode.CONFLICT, "An application is pending");
        require(applications.selectLatestApproved(profileId) == null, ErrorCode.CONFLICT, "Certification already approved");
        ExpertApplication application = new ExpertApplication();
        application.setExpertId(profileId);
        application.setSpecialty(text(request.specialty, 120));
        application.setBio(text(request.bio, 5000));
        try { changed(applications.insert(application)); }
        catch (DuplicateKeyException conflict) { throw new BizException(ErrorCode.CONFLICT, "An application is pending"); }
        evidence.bind(ExpertEvidence.CERT, application.getId(), files);
        access.audit(actor, "APPLICANT", "CERTIFICATION", application.getId(), null, "PENDING_REVIEW");
        return application.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, ExpertRequests.Review request) {
        LoginUser actor = access.administrator();
        ExpertApplication row = found(applications.selectById(id));
        ExpertProfile profile = found(profiles.selectByIdForUpdate(row.getExpertId()));
        require(!actor.getUserId().equals(profile.getUserId()), ErrorCode.FORBIDDEN, "Self-review is prohibited");
        ExpertApplication pending = applications.selectPending(profile.getId());
        require(pending != null && id.equals(pending.getId()), ErrorCode.CONFLICT, "Application is no longer pending");
        require(request.decision == ExpertApplicationStatus.APPROVED || request.decision == ExpertApplicationStatus.REJECTED,
                ErrorCode.BAD_REQUEST, "Select a final decision");
        String note = request.decision == ExpertApplicationStatus.REJECTED ? text(request.note, 1000) : request.note;
        require(users.isEnabledUser(profile.getUserId()), ErrorCode.CONFLICT, "Applicant is not active");
        if (request.decision == ExpertApplicationStatus.APPROVED) {
            ExpertRoleGrant adapter = grants.getIfAvailable();
            require(adapter != null, ErrorCode.CONFLICT, "M1 additive expert grant is unavailable");
            Set<String> existing = users.findRoleCodes(profile.getUserId());
            adapter.ensureExpertRole(profile.getUserId());
            Set<String> granted = users.findRoleCodes(profile.getUserId());
            require(granted.contains(RoleCode.EXPERT.getCode()) && granted.containsAll(existing),
                    ErrorCode.CONFLICT, "M1 did not confirm the expert grant");
        }
        changed(applications.review(id, profile.getId(), actor.getUserId(), request.decision, note));
        notices.send(profile.getUserId(), "EXPERT_CERT", "Certification reviewed", "Your certification status changed.",
                ExpertEvidence.CERT, id, null);
        access.audit(actor, "ADMIN", "CERTIFICATION", id, pending.getStatus(), request.decision);
    }

    public ExpertViews.Application current() {
        List<ExpertViews.Application> history = history();
        return history.isEmpty() ? null : history.get(0);
    }

    public List<ExpertViews.Application> history() {
        ExpertProfile profile = profiles.selectByUserId(access.user().getUserId());
        return profile == null ? Collections.emptyList() : applications.selectHistory(profile.getId()).stream()
                .map(a -> new ExpertViews.Application(a, true, Collections.emptyList())).collect(Collectors.toList());
    }

    public ExpertViews.Application detail(Long id) {
        LoginUser actor = access.user();
        ExpertApplication row = found(applications.selectById(id));
        ExpertProfile profile = found(profiles.selectById(row.getExpertId()));
        require(actor.getUserId().equals(profile.getUserId()) || access.isAdmin(actor),
                ErrorCode.NOT_FOUND, "Application unavailable");
        return new ExpertViews.Application(row, true, evidence.visible(ExpertEvidence.CERT, id, profile.getUserId(), true));
    }

    @Transactional(readOnly = true)
    public PageResult<ExpertViews.Application> adminPage(ExpertReviewQuery query) {
        access.administrator();
        if (query.getApplicationStatus() == null) { query.setApplicationStatus(ExpertApplicationStatus.PENDING_REVIEW); }
        return page(query, applications.countAdminPage(query), () -> applications.selectAdminPage(query).stream()
                .map(a -> new ExpertViews.Application(a, false, Collections.emptyList())).collect(Collectors.toList()));
    }

    public PageResult<ExpertViews.Specialist> available(ExpertReviewQuery query) {
        access.user();
        List<ExpertViews.Specialist> eligible = new ArrayList<>();
        String terms = query.getKeyword() == null ? "" : query.getKeyword().trim().toLowerCase(Locale.ROOT);
        for (ExpertProfile profile : profiles.selectCertifiedProfiles()) {
            LoginUser user = access.certifiedAccount(profile);
            if (user == null) { continue; }
            ExpertApplication row = applications.selectLatestApproved(profile.getId());
            if (row != null && (row.getSpecialty() + " " + user.getRealName()).toLowerCase(Locale.ROOT).contains(terms)) {
                eligible.add(new ExpertViews.Specialist(profile.getId(), user.getRealName(), row.getSpecialty()));
            }
        }
        return page(query, eligible.size(), () -> eligible.subList(query.getOffset(),
                Math.min(query.getOffset() + query.getSafePageSize(), eligible.size())));
    }
}
