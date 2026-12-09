package edu.bjfu.senzhi.backend.module.org.service.impl;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.org.dto.MemberQuery;
import edu.bjfu.senzhi.backend.module.org.dto.MemberSaveRequest;
import edu.bjfu.senzhi.backend.module.org.dto.OrgQuery;
import edu.bjfu.senzhi.backend.module.org.dto.OrgSaveRequest;
import edu.bjfu.senzhi.backend.module.org.dto.ProjectQuery;
import edu.bjfu.senzhi.backend.module.org.dto.ProjectSaveRequest;
import edu.bjfu.senzhi.backend.module.org.entity.FieldProject;
import edu.bjfu.senzhi.backend.module.org.entity.OrgMember;
import edu.bjfu.senzhi.backend.module.org.entity.Organization;
import edu.bjfu.senzhi.backend.module.org.mapper.OrgMemberMapper;
import edu.bjfu.senzhi.backend.module.org.mapper.OrganizationMapper;
import edu.bjfu.senzhi.backend.module.org.mapper.ProjectMapper;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessScope;
import edu.bjfu.senzhi.backend.module.org.service.OrgService;
import edu.bjfu.senzhi.backend.module.org.vo.OrgMemberVO;
import edu.bjfu.senzhi.backend.module.org.vo.OrganizationVO;
import edu.bjfu.senzhi.backend.module.org.vo.ProjectVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 单位、成员和调查项目业务层。
 *
 * <p>Controller 把用户请求交给本类；本类负责校验业务规则，再通过 Mapper 读写数据库。
 * 答辩时可以把这一层理解为“真正的业务规则放在这里”。</p>
 */
@Service
public class OrgServiceImpl implements OrgService {
    private static final Set<String> ORG_STATUSES = set("ACTIVE", "INACTIVE");
    private static final Set<String> PROJECT_STATUSES = set("ACTIVE", "ARCHIVED");
    private static final Set<String> DUTIES = set("MANAGER", "WORKER", "EXPERT");

    private final OrganizationMapper organizationMapper;
    private final OrgMemberMapper memberMapper;
    private final ProjectMapper projectMapper;

    public OrgServiceImpl(OrganizationMapper organizationMapper,
                          OrgMemberMapper memberMapper,
                          ProjectMapper projectMapper) {
        this.organizationMapper = organizationMapper;
        this.memberMapper = memberMapper;
        this.projectMapper = projectMapper;
    }

    /**
     * 单位分页查询。
     *
     * <p>步骤：
     * 1. 先查总条数；
     * 2. 没有数据直接返回空分页；
     * 3. 修正非法页码；
     * 4. 查询当前页数据；
     * 5. 包装成 PageResult。</p>
     */
    @Override
    public PageResult<OrganizationVO> pageOrganizations(OrgQuery query, OrgAccessScope scope) {
        OrgQuery q = query == null ? new OrgQuery() : query;
        long total = organizationMapper.countPage(q, scope.getOrgIds(), scope.isGlobalAdmin());
        if (total == 0) {
            return PageResult.of(Collections.<OrganizationVO>emptyList(), 0L,
                    q.getSafePage(), q.getSafePageSize());
        }
        int page = q.resolveValidPage(total);
        q.setPage(page);
        List<OrganizationVO> rows = organizationMapper.selectPage(
                q, scope.getOrgIds(), scope.isGlobalAdmin());
        decorateOrganizationStatus(rows);
        return PageResult.of(rows, total, page, q.getSafePageSize());
    }

    @Override
    public OrganizationVO organizationDetail(Long id, OrgAccessScope scope) {
        OrganizationVO vo = organizationMapper.selectDetail(id);
        if (vo == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "单位不存在或已删除");
        }
        if (!scope.canReadOrg(id)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权访问其他单位");
        }
        decorateOrganizationStatus(Collections.singletonList(vo));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createOrganization(OrgSaveRequest request) {
        if (organizationMapper.selectByCode(normalizeCode(request.getCode())) != null) {
            throw new BizException(ErrorCode.CONFLICT, "单位编码已存在");
        }
        Organization organization = new Organization();
        applyOrganization(organization, request);
        try {
            organizationMapper.insert(organization);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.CONFLICT, "单位编码已存在");
        }
        return organization.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateOrganization(Long id, OrgSaveRequest request) {
        if (organizationMapper.selectById(id) == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "单位不存在或已删除");
        }
        Organization sameCode = organizationMapper.selectByCode(normalizeCode(request.getCode()));
        if (sameCode != null && !id.equals(sameCode.getId())) {
            throw new BizException(ErrorCode.CONFLICT, "单位编码已被其他单位使用");
        }
        Organization organization = new Organization();
        organization.setId(id);
        applyOrganization(organization, request);
        try {
            organizationMapper.update(organization);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.CONFLICT, "单位编码已存在");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrganization(Long id, OrgAccessScope scope) {
        if (!scope.isGlobalAdmin()) {
            throw new BizException(ErrorCode.FORBIDDEN, "只有系统管理员可以停用单位");
        }
        Organization organization = organizationMapper.selectById(id);
        if (organization == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "单位不存在或已删除");
        }
        if (organizationMapper.countRelatedProjects(id) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "单位下仍有调查项目，请先归档项目");
        }
        organizationMapper.markDeleted(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchDeleteResult batchDeleteOrganizations(List<Long> ids, OrgAccessScope scope) {
        BatchDeleteResult result = new BatchDeleteResult();
        if (ids == null) {
            return result;
        }
        for (Long id : ids) {
            if (id == null) {
                result.addFailure(null, null, "单位ID为空");
                continue;
            }
            Organization organization = organizationMapper.selectById(id);
            if (organization == null) {
                result.addFailure(id, null, "单位不存在或已删除");
            } else if (!scope.isGlobalAdmin()) {
                result.addFailure(id, organization.getName(), "只有系统管理员可以停用单位");
            } else if (organizationMapper.countRelatedProjects(id) > 0) {
                result.addFailure(id, organization.getName(), "单位下仍有调查项目");
            } else if (organizationMapper.markDeleted(id) > 0) {
                result.addSuccess();
            } else {
                result.addFailure(id, organization.getName(), "停用失败");
            }
        }
        return result;
    }

    @Override
    public PageResult<OrgMemberVO> pageMembers(Long orgId, MemberQuery query,
                                                OrgAccessScope scope) {
        requireRead(orgId, scope);
        MemberQuery q = query == null ? new MemberQuery() : query;
        long total = memberMapper.countPage(orgId, q);
        if (total == 0) {
            return PageResult.of(Collections.<OrgMemberVO>emptyList(), 0L,
                    q.getSafePage(), q.getSafePageSize());
        }
        int page = q.resolveValidPage(total);
        q.setPage(page);
        List<OrgMemberVO> rows = memberMapper.selectPage(orgId, q);
        for (OrgMemberVO row : rows) {
            row.setDutyName(dutyName(row.getDuty()));
            row.setStatusName(activeName(row.getStatus()));
        }
        return PageResult.of(rows, total, page, q.getSafePageSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addMember(Long orgId, MemberSaveRequest request, OrgAccessScope scope) {
        requireManage(orgId, scope);
        if (memberMapper.selectActiveByOrgAndUser(orgId, request.getUserId()) != null) {
            throw new BizException(ErrorCode.CONFLICT, "该用户已经是本单位有效成员");
        }
        OrgMember member = new OrgMember();
        member.setOrgId(orgId);
        member.setUserId(request.getUserId());
        member.setDuty(normalizeDuty(request.getDuty()));
        member.setStatus(normalizeStatus(request.getStatus(), ORG_STATUSES, "ACTIVE", "成员状态不合法"));
        try {
            memberMapper.insert(member);
        } catch (DuplicateKeyException e) {
            if (memberMapper.reactivate(orgId, request.getUserId(),
                    member.getDuty(), member.getStatus()) == 0) {
                throw new BizException(ErrorCode.CONFLICT, "该用户在单位中的成员关系已存在");
            }
            OrgMember restored = memberMapper.selectActiveByOrgAndUser(
                    orgId, request.getUserId());
            return restored == null ? null : restored.getId();
        }
        return member.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMember(Long orgId, Long memberId, MemberSaveRequest request,
                             OrgAccessScope scope) {
        requireManage(orgId, scope);
        OrgMember member = memberMapper.selectById(memberId);
        if (member == null || !orgId.equals(member.getOrgId())) {
            throw new BizException(ErrorCode.NOT_FOUND, "单位成员不存在");
        }
        String nextDuty = normalizeDuty(request.getDuty());
        String nextStatus = normalizeStatus(
                request.getStatus(), ORG_STATUSES, "ACTIVE", "成员状态不合法");
        boolean removesManager = "MANAGER".equals(member.getDuty())
                && "ACTIVE".equals(member.getStatus())
                && (!"MANAGER".equals(nextDuty) || !"ACTIVE".equals(nextStatus));
        if (removesManager && memberMapper.countActiveManagers(orgId) <= 1) {
            throw new BizException(ErrorCode.CONFLICT, "不能移除本单位最后一个有效管理者");
        }
        member.setDuty(nextDuty);
        member.setStatus(nextStatus);
        memberMapper.update(member);
    }

    @Override
    public PageResult<ProjectVO> pageProjects(ProjectQuery query, OrgAccessScope scope) {
        ProjectQuery q = query == null ? new ProjectQuery() : query;
        if (q.getOrgId() != null && !scope.canReadOrg(q.getOrgId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权访问其他单位的项目");
        }
        long total = projectMapper.countPage(q, scope.getOrgIds(), scope.isGlobalAdmin());
        if (total == 0) {
            return PageResult.of(Collections.<ProjectVO>emptyList(), 0L,
                    q.getSafePage(), q.getSafePageSize());
        }
        int page = q.resolveValidPage(total);
        q.setPage(page);
        List<ProjectVO> rows = projectMapper.selectPage(
                q, scope.getOrgIds(), scope.isGlobalAdmin());
        decorateProjectStatus(rows);
        return PageResult.of(rows, total, page, q.getSafePageSize());
    }

    @Override
    public ProjectVO projectDetail(Long id, OrgAccessScope scope) {
        ProjectVO vo = projectMapper.selectDetail(id);
        if (vo == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "项目不存在或已删除");
        }
        if (!scope.canReadOrg(vo.getOrgId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权访问其他单位的项目");
        }
        decorateProjectStatus(Collections.singletonList(vo));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProject(ProjectSaveRequest request, OrgAccessScope scope) {
        requireManage(request.getOrgId(), scope);
        validateProjectRequest(request);
        FieldProject project = new FieldProject();
        applyProject(project, request);
        projectMapper.insert(project);
        return project.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProject(Long id, ProjectSaveRequest request, OrgAccessScope scope) {
        FieldProject existing = projectMapper.selectById(id);
        if (existing == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "项目不存在或已删除");
        }
        requireManage(existing.getOrgId(), scope);
        requireManage(request.getOrgId(), scope);
        validateProjectRequest(request);
        FieldProject project = new FieldProject();
        project.setId(id);
        applyProject(project, request);
        projectMapper.update(project);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteProject(Long id, OrgAccessScope scope) {
        FieldProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "项目不存在或已删除");
        }
        requireManage(project.getOrgId(), scope);
        if (projectMapper.countRelatedAreas(id) > 0 || projectMapper.countRelatedTasks(id) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "项目下仍有作业区或任务，请先停用并归档");
        }
        projectMapper.markDeleted(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchDeleteResult batchDeleteProjects(List<Long> ids, OrgAccessScope scope) {
        BatchDeleteResult result = new BatchDeleteResult();
        if (ids == null) {
            return result;
        }
        for (Long id : ids) {
            if (id == null) {
                result.addFailure(null, null, "项目ID为空");
                continue;
            }
            FieldProject project = projectMapper.selectById(id);
            if (project == null) {
                result.addFailure(id, null, "项目不存在或已删除");
            } else if (!scope.canManageOrg(project.getOrgId())) {
                result.addFailure(id, project.getName(), "无权删除其他单位的项目");
            } else if (projectMapper.countRelatedAreas(id) > 0
                    || projectMapper.countRelatedTasks(id) > 0) {
                result.addFailure(id, project.getName(), "项目下仍有作业区或任务");
            } else if (projectMapper.markDeleted(id) > 0) {
                result.addSuccess();
            } else {
                result.addFailure(id, project.getName(), "删除失败");
            }
        }
        return result;
    }

    private void applyOrganization(Organization organization, OrgSaveRequest request) {
        organization.setName(request.getName().trim());
        organization.setCode(normalizeCode(request.getCode()));
        organization.setIntro(trimToNull(request.getIntro()));
        organization.setStatus(normalizeStatus(
                request.getStatus(), ORG_STATUSES, "ACTIVE", "单位状态不合法"));
    }

    private void validateProjectRequest(ProjectSaveRequest request) {
        if (request.getStartAt() != null && request.getEndAt() != null
                && request.getStartAt().isAfter(request.getEndAt())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "项目开始日期不能晚于结束日期");
        }
        if (request.getLeaderId() != null
                && memberMapper.selectActiveByOrgAndUser(
                        request.getOrgId(), request.getLeaderId()) == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "项目负责人必须属于该单位的有效成员");
        }
    }

    private void applyProject(FieldProject project, ProjectSaveRequest request) {
        project.setOrgId(request.getOrgId());
        project.setName(request.getName().trim());
        project.setLeaderId(request.getLeaderId());
        project.setStartAt(request.getStartAt());
        project.setEndAt(request.getEndAt());
        project.setDescription(trimToNull(request.getDescription()));
        project.setStatus(normalizeStatus(
                request.getStatus(), PROJECT_STATUSES, "ACTIVE", "项目状态不合法"));
    }

    private void requireRead(Long orgId, OrgAccessScope scope) {
        if (!scope.canReadOrg(orgId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权访问其他单位");
        }
    }

    private void requireManage(Long orgId, OrgAccessScope scope) {
        if (!scope.canManageOrg(orgId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "只有本单位管理者或系统管理员可以操作");
        }
    }

    private String normalizeCode(String code) {
        String value = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        if (value.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "单位编码不能为空");
        }
        return value;
    }

    private String normalizeDuty(String duty) {
        String value = duty == null || duty.trim().isEmpty()
                ? "WORKER" : duty.trim().toUpperCase(Locale.ROOT);
        if (!DUTIES.contains(value)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "成员职责不合法");
        }
        return value;
    }

    private String normalizeStatus(String status, Set<String> allowed,
                                   String defaultValue, String message) {
        String value = status == null || status.trim().isEmpty()
                ? defaultValue : status.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(value)) {
            throw new BizException(ErrorCode.BAD_REQUEST, message);
        }
        return value;
    }

    private void decorateOrganizationStatus(List<OrganizationVO> rows) {
        for (OrganizationVO row : rows) {
            row.setStatusName(activeName(row.getStatus()));
        }
    }

    private void decorateProjectStatus(List<ProjectVO> rows) {
        for (ProjectVO row : rows) {
            String status = row.getStatus();
            row.setStatusName("ACTIVE".equals(status) ? "进行中"
                    : "ARCHIVED".equals(status) ? "已归档" : status);
        }
    }

    private String activeName(String status) {
        return "ACTIVE".equals(status) ? "启用" : "INACTIVE".equals(status) ? "停用" : status;
    }

    private String dutyName(String duty) {
        return "MANAGER".equals(duty) ? "单位管理者"
                : "WORKER".equals(duty) ? "作业人员"
                : "EXPERT".equals(duty) ? "专家" : duty;
    }

    private String trimToNull(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }

    private static Set<String> set(String... values) {
        Set<String> result = new HashSet<String>();
        Collections.addAll(result, values);
        return Collections.unmodifiableSet(result);
    }
}
