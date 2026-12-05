package edu.bjfu.senzhi.backend.module.org.service;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** 当前登录账号在 M7 中可见、可管理的单位范围。 */
public final class OrgAccessScope {
    private final Long userId;
    private final boolean globalAdmin;
    private final boolean orgManager;
    private final boolean fieldWorker;
    private final Set<Long> orgIds;
    private final Set<Long> managedOrgIds;

    public OrgAccessScope(Long userId, boolean globalAdmin, boolean orgManager,
                          boolean fieldWorker, Set<Long> orgIds,
                          Set<Long> managedOrgIds) {
        this.userId = userId;
        this.globalAdmin = globalAdmin;
        this.orgManager = orgManager;
        this.fieldWorker = fieldWorker;
        this.orgIds = orgIds == null || orgIds.isEmpty()
                ? Collections.<Long>emptySet()
                : Collections.unmodifiableSet(new HashSet<Long>(orgIds));
        this.managedOrgIds = managedOrgIds == null || managedOrgIds.isEmpty()
                ? Collections.<Long>emptySet()
                : Collections.unmodifiableSet(new HashSet<Long>(managedOrgIds));
    }

    public Long getUserId() { return userId; }
    public boolean isGlobalAdmin() { return globalAdmin; }
    public boolean isOrgManager() { return orgManager; }
    public boolean isFieldWorker() { return fieldWorker; }
    public Set<Long> getOrgIds() { return orgIds; }
    public Set<Long> getManagedOrgIds() { return managedOrgIds; }

    public boolean canReadOrg(Long orgId) {
        return globalAdmin || (orgId != null && orgIds.contains(orgId));
    }

    public boolean canManageOrg(Long orgId) {
        return globalAdmin
                || (orgManager && orgId != null && managedOrgIds.contains(orgId));
    }
}
