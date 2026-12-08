package edu.bjfu.senzhi.backend.module.org.service;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 当前登录用户的数据范围。
 *
 * <p>可以把它理解成一张“权限通行证”：
 * globalAdmin 表示能看全平台；
 * orgIds 表示能读哪些单位；
 * managedOrgIds 表示能修改哪些单位。</p>
 */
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

    /** 能读取该单位的数据。全局管理员，或该单位在用户单位集合中。 */
    public boolean canReadOrg(Long orgId) {
        return globalAdmin || (orgId != null && orgIds.contains(orgId));
    }

    /** 能修改该单位的数据。全局管理员，或该用户是该单位的有效管理者。 */
    public boolean canManageOrg(Long orgId) {
        return globalAdmin
                || (orgManager && orgId != null && managedOrgIds.contains(orgId));
    }
}
