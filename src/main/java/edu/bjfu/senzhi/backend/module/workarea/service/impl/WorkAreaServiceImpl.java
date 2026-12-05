package edu.bjfu.senzhi.backend.module.workarea.service.impl;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.org.entity.FieldProject;
import edu.bjfu.senzhi.backend.module.org.mapper.OrgMemberMapper;
import edu.bjfu.senzhi.backend.module.org.mapper.ProjectMapper;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessScope;
import edu.bjfu.senzhi.backend.module.workarea.dto.WorkAreaQuery;
import edu.bjfu.senzhi.backend.module.workarea.dto.WorkAreaSaveRequest;
import edu.bjfu.senzhi.backend.module.workarea.entity.WorkArea;
import edu.bjfu.senzhi.backend.module.workarea.mapper.WorkAreaMapper;
import edu.bjfu.senzhi.backend.module.workarea.service.WorkAreaService;
import edu.bjfu.senzhi.backend.module.workarea.support.GeoBoundarySupport;
import edu.bjfu.senzhi.backend.module.workarea.vo.WorkAreaVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 作业区/分区服务实现。 */
@Service
public class WorkAreaServiceImpl implements WorkAreaService {
    private static final Set<String> AREA_TYPES = set("RECT", "POLYGON", "CIRCLE");
    private static final Set<String> AREA_STATUSES = set("ACTIVE", "INACTIVE");

    private final WorkAreaMapper areaMapper;
    private final ProjectMapper projectMapper;
    private final OrgMemberMapper memberMapper;

    public WorkAreaServiceImpl(WorkAreaMapper areaMapper,
                               ProjectMapper projectMapper,
                               OrgMemberMapper memberMapper) {
        this.areaMapper = areaMapper;
        this.projectMapper = projectMapper;
        this.memberMapper = memberMapper;
    }

    @Override
    public PageResult<WorkAreaVO> page(WorkAreaQuery query, OrgAccessScope scope) {
        WorkAreaQuery q = query == null ? new WorkAreaQuery() : query;
        if (q.getProjectId() != null) {
            FieldProject project = requireProject(q.getProjectId());
            requireRead(project.getOrgId(), scope);
        }
        long total = areaMapper.countPage(q, scope.getOrgIds(), scope.isGlobalAdmin());
        if (total == 0) {
            return PageResult.of(Collections.<WorkAreaVO>emptyList(), 0L,
                    q.getSafePage(), q.getSafePageSize());
        }
        int page = q.resolveValidPage(total);
        q.setPage(page);
        List<WorkAreaVO> rows = areaMapper.selectPage(
                q, scope.getOrgIds(), scope.isGlobalAdmin());
        decorate(rows);
        return PageResult.of(rows, total, page, q.getSafePageSize());
    }

    @Override
    public WorkAreaVO detail(Long id, OrgAccessScope scope) {
        WorkAreaVO vo = areaMapper.selectDetail(id);
        if (vo == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "作业区不存在或已删除");
        }
        requireRead(vo.getOrgId(), scope);
        List<WorkAreaVO> children = areaMapper.selectChildren(id);
        decorate(children);
        vo.setChildren(children);
        decorate(Collections.singletonList(vo));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(WorkAreaSaveRequest request, OrgAccessScope scope) {
        FieldProject project = requireProject(request.getProjectId());
        requireManage(project.getOrgId(), scope);
        WorkArea area = new WorkArea();
        area.setOrgId(project.getOrgId());
        area.setVersion(1);
        applyRequest(area, request, null);
        validateHierarchyAndGeometry(area, project, null, request.getAllowOverlap());
        areaMapper.insert(area);
        return area.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, WorkAreaSaveRequest request, OrgAccessScope scope) {
        WorkArea existing = areaMapper.selectById(id);
        if (existing == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "作业区不存在或已删除");
        }
        requireManage(existing.getOrgId(), scope);
        if (request.getVersion() != null && !request.getVersion().equals(existing.getVersion())) {
            throw new BizException(ErrorCode.CONFLICT, "区域已被其他操作修改，请刷新后重试");
        }
        if (!existing.getProjectId().equals(request.getProjectId())) {
            throw new BizException(ErrorCode.CONFLICT, "作业区不允许跨项目移动");
        }
        FieldProject project = requireProject(existing.getProjectId());
        WorkArea candidate = new WorkArea();
        candidate.setId(existing.getId());
        candidate.setOrgId(existing.getOrgId());
        candidate.setVersion((existing.getVersion() == null ? 1 : existing.getVersion()) + 1);
        applyRequest(candidate, request, existing);
        validateHierarchyAndGeometry(candidate, project, existing.getId(), request.getAllowOverlap());
        candidate.setProjectId(existing.getProjectId());
        areaMapper.update(candidate);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, OrgAccessScope scope) {
        WorkArea area = areaMapper.selectById(id);
        if (area == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "作业区不存在或已删除");
        }
        requireManage(area.getOrgId(), scope);
        if (areaMapper.countRelatedChildren(id) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "请先处理区域下的分区");
        }
        if (areaMapper.countRelatedTasks(id) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "区域已有任务，不能直接删除；可停用保留历史");
        }
        areaMapper.markDeleted(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchDeleteResult batchDelete(List<Long> ids, OrgAccessScope scope) {
        BatchDeleteResult result = new BatchDeleteResult();
        if (ids == null) {
            return result;
        }
        for (Long id : ids) {
            if (id == null) {
                result.addFailure(null, null, "区域ID为空");
                continue;
            }
            WorkArea area = areaMapper.selectById(id);
            if (area == null) {
                result.addFailure(id, null, "作业区不存在或已删除");
            } else if (!scope.canManageOrg(area.getOrgId())) {
                result.addFailure(id, area.getName(), "无权删除其他单位的作业区");
            } else if (areaMapper.countRelatedChildren(id) > 0) {
                result.addFailure(id, area.getName(), "区域下仍有分区");
            } else if (areaMapper.countRelatedTasks(id) > 0) {
                result.addFailure(id, area.getName(), "区域已有任务，应停用以保留历史");
            } else if (areaMapper.markDeleted(id) > 0) {
                result.addSuccess();
            } else {
                result.addFailure(id, area.getName(), "删除失败");
            }
        }
        return result;
    }

    private void applyRequest(WorkArea area, WorkAreaSaveRequest request, WorkArea existing) {
        String type = request.getAreaType() == null
                ? existing == null ? "POLYGON" : existing.getAreaType()
                : request.getAreaType().trim().toUpperCase(Locale.ROOT);
        if (!AREA_TYPES.contains(type)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "区域类型必须为 RECT、POLYGON 或 CIRCLE");
        }
        area.setProjectId(request.getProjectId());
        area.setParentId(request.getParentId());
        area.setAreaNo(trimToNull(request.getAreaNo()));
        area.setName(request.getName().trim());
        area.setAreaType(type);
        area.setLeaderId(request.getLeaderId());
        area.setHabitat(trimToNull(request.getHabitat()));
        area.setFocusSpecies(trimToNull(request.getFocusSpecies()));
        area.setAdminRegion(trimToNull(request.getAdminRegion()));
        area.setDescription(trimToNull(request.getDescription()));
        String status = request.getStatus() == null || request.getStatus().trim().isEmpty()
                ? "ACTIVE" : request.getStatus().trim().toUpperCase(Locale.ROOT);
        if (!AREA_STATUSES.contains(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "区域状态不合法");
        }
        area.setStatus(status);

        if ("CIRCLE".equals(type)) {
            GeoBoundarySupport.validateCoordinate(request.getCenterLng(), request.getCenterLat());
            if (request.getRadiusM() == null
                    || request.getRadiusM().compareTo(BigDecimal.ONE) < 0
                    || request.getRadiusM().compareTo(new BigDecimal("100000")) > 0) {
                throw new BizException(ErrorCode.BAD_REQUEST,
                        "圆形区域半径必须在1至100000米之间");
            }
            area.setCenterLng(GeoBoundarySupport.scale6(request.getCenterLng()));
            area.setCenterLat(GeoBoundarySupport.scale6(request.getCenterLat()));
            area.setRadiusM(request.getRadiusM().setScale(2, RoundingMode.HALF_UP));
            area.setBoundaryJson(null);
        } else {
            String boundary = GeoBoundarySupport.normalizePolygon(request.getBoundaryJson());
            BigDecimal[] centroid = GeoBoundarySupport.polygonCentroid(boundary);
            area.setBoundaryJson(boundary);
            area.setCenterLng(request.getCenterLng() == null
                    ? centroid[0] : GeoBoundarySupport.scale6(request.getCenterLng()));
            area.setCenterLat(request.getCenterLat() == null
                    ? centroid[1] : GeoBoundarySupport.scale6(request.getCenterLat()));
            GeoBoundarySupport.validateCoordinate(area.getCenterLng(), area.getCenterLat());
            area.setRadiusM(null);
        }
    }

    private void validateHierarchyAndGeometry(WorkArea area, FieldProject project,
                                              Long excludeId, Boolean allowOverlap) {
        if (!"ACTIVE".equals(project.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "所属项目已归档，不能维护作业区");
        }
        if (area.getParentId() != null) {
            if (area.getId() != null && area.getId().equals(area.getParentId())) {
                throw new BizException(ErrorCode.BAD_REQUEST, "分区不能以自身作为父区域");
            }
            WorkArea parent = areaMapper.selectById(area.getParentId());
            if (parent == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "父作业区不存在");
            }
            if (!project.getId().equals(parent.getProjectId())
                    || !area.getOrgId().equals(parent.getOrgId())) {
                throw new BizException(ErrorCode.BAD_REQUEST, "父作业区必须属于同一单位和项目");
            }
            if (parent.getParentId() != null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "仅支持父作业区下的一级分区");
            }
            if (!"ACTIVE".equals(parent.getStatus())) {
                throw new BizException(ErrorCode.CONFLICT, "父作业区已停用，不能维护分区");
            }
            if (!GeoBoundarySupport.contains(parent, area)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "分区边界必须完全位于父作业区范围内");
            }
        }
        if (area.getLeaderId() != null
                && memberMapper.selectActiveByOrgAndUser(
                        area.getOrgId(), area.getLeaderId()) == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "区域负责人必须属于该单位的有效成员");
        }
        if (!Boolean.TRUE.equals(allowOverlap)) {
            List<WorkArea> siblings = areaMapper.selectSiblings(
                    area.getProjectId(), area.getParentId(), excludeId);
            for (WorkArea sibling : siblings) {
                if (GeoBoundarySupport.overlaps(area, sibling)) {
                    throw new BizException(ErrorCode.CONFLICT,
                            "区域与“" + sibling.getName() + "”重叠；确认允许后设置 allowOverlap=true");
                }
            }
        }
    }

    private FieldProject requireProject(Long projectId) {
        FieldProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "所属项目不存在");
        }
        return project;
    }

    private void requireRead(Long orgId, OrgAccessScope scope) {
        if (!scope.canReadOrg(orgId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权访问其他单位的作业区");
        }
    }

    private void requireManage(Long orgId, OrgAccessScope scope) {
        if (!scope.canManageOrg(orgId)) {
            throw new BizException(ErrorCode.FORBIDDEN,
                    "只有本单位管理者或系统管理员可以维护作业区");
        }
    }

    private void decorate(List<WorkAreaVO> rows) {
        for (WorkAreaVO row : rows) {
            row.setStatusName("ACTIVE".equals(row.getStatus()) ? "启用" : "停用");
        }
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
