package edu.bjfu.senzhi.backend.module.org.service.impl;

import edu.bjfu.senzhi.backend.module.org.mapper.OrgMemberMapper;
import edu.bjfu.senzhi.backend.module.org.service.OrgMembershipQueryService;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** M7 单位成员只读查询实现。 */
@Service
public class OrgMembershipQueryServiceImpl implements OrgMembershipQueryService {
    private final OrgMemberMapper memberMapper;

    public OrgMembershipQueryServiceImpl(OrgMemberMapper memberMapper) {
        this.memberMapper = memberMapper;
    }

    @Override
    public Set<Long> findActiveOrgIds(Long userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        List<Long> ids = memberMapper.selectActiveOrgIdsByUser(userId);
        return ids == null ? Collections.<Long>emptySet() : new LinkedHashSet<Long>(ids);
    }

    @Override
    public Set<Long> findActiveManagedOrgIds(Long userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        List<Long> ids = memberMapper.selectActiveManagedOrgIdsByUser(userId);
        return ids == null ? Collections.<Long>emptySet() : new LinkedHashSet<Long>(ids);
    }

    @Override
    public boolean isActiveMember(Long orgId, Long userId) {
        return orgId != null && userId != null
                && memberMapper.selectActiveByOrgAndUser(orgId, userId) != null;
    }
}
