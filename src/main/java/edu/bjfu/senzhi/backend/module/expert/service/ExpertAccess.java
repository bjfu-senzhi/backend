package edu.bjfu.senzhi.backend.module.expert.service;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.*;
import edu.bjfu.senzhi.backend.common.security.*;
import edu.bjfu.senzhi.backend.module.auth.service.UserQueryService;
import edu.bjfu.senzhi.backend.module.expert.entity.ExpertProfile;
import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertApplicationMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertProfileMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.function.Supplier;

@Component
class ExpertAccess {
    private static final Logger LOG = LoggerFactory.getLogger(ExpertAccess.class);
    private final UserQueryService users;
    private final ExpertProfileMapper profiles;
    private final ExpertApplicationMapper applications;

    ExpertAccess(UserQueryService users, ExpertProfileMapper profiles, ExpertApplicationMapper applications) {
        this.users = users; this.profiles = profiles; this.applications = applications;
    }

    LoginUser user() {
        LoginUser fresh = users.getLoginUser(AuthContext.getCurrentUserId());
        require(fresh != null, ErrorCode.UNAUTHORIZED, "Account is not active");
        return fresh;
    }

    LoginUser administrator() {
        LoginUser actor = user();
        require(isAdmin(actor), ErrorCode.FORBIDDEN, "Platform administration required");
        return actor;
    }

    boolean isAdmin(LoginUser actor) {
        return actor.isSuperAdmin() || actor.getRoles().contains(RoleCode.SYS_ADMIN.getCode());
    }

    ExpertProfile expert(LoginUser actor) {
        ExpertProfile profile = profiles.selectByUserId(actor.getUserId());
        require(profile != null && isCertified(profile, actor), ErrorCode.FORBIDDEN, "Active certification required");
        return profile;
    }

    LoginUser eligibleExpert(ExpertProfile profile) {
        require(profile != null, ErrorCode.NOT_FOUND, "Expert profile unavailable");
        LoginUser actor = users.getLoginUser(profile.getUserId());
        require(isCertified(profile, actor), ErrorCode.CONFLICT, "Expert is unavailable");
        return actor;
    }

    LoginUser certifiedAccount(ExpertProfile profile) {
        LoginUser actor = users.getLoginUser(profile.getUserId());
        return isCertified(profile, actor) ? actor : null;
    }

    private boolean isCertified(ExpertProfile profile, LoginUser actor) {
        return actor != null && actor.getRoles().contains(RoleCode.EXPERT.getCode())
                && applications.selectLatestApproved(profile.getId()) != null;
    }

    void audit(LoginUser actor, String mode, String event, Long id, Object from, Object to) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() {
                    LOG.info("m6 event={} actor={} execution={} roles={} object={} previous={} next={} outcome=COMMITTED",
                            event, actor.getUserId(), mode, actor.getRoles(), id, from, to);
                }
            });
        }
    }

    static void require(boolean valid, ErrorCode error, String message) {
        if (!valid) { throw new BizException(error, message); }
    }

    static <T> T found(T value) {
        require(value != null, ErrorCode.NOT_FOUND, "Resource unavailable");
        return value;
    }

    static void changed(int rows) {
        require(rows == 1, ErrorCode.CONFLICT, "The state or version changed");
    }

    static void version(Long actual, Long expected) {
        require(actual.equals(expected), ErrorCode.CONFLICT, "The state or version changed");
    }

    static String text(String input, int max) {
        String value = input == null ? "" : input.trim();
        require(!value.isEmpty() && value.length() <= max, ErrorCode.BAD_REQUEST, "Invalid text length");
        return value;
    }

    static <T> PageResult<T> page(PageQuery query, long total, Supplier<List<T>> rows) {
        query.setPage(query.resolveValidPage(total));
        return PageResult.of(total == 0 ? java.util.Collections.emptyList() : rows.get(), total,
                query.getSafePage(), query.getSafePageSize());
    }
}
