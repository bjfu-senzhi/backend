package edu.bjfu.senzhi.backend.module.taskplan.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.common.security.RoleCode;
import edu.bjfu.senzhi.backend.module.audit.service.BizHistoryService;
import edu.bjfu.senzhi.backend.module.audit.service.HistoryReason;
import edu.bjfu.senzhi.backend.module.org.entity.FieldProject;
import edu.bjfu.senzhi.backend.module.org.mapper.OrgMemberMapper;
import edu.bjfu.senzhi.backend.module.org.mapper.ProjectMapper;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessScope;
import edu.bjfu.senzhi.backend.module.notification.service.NotificationService;
import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskQuery;
import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskReassignRequest;
import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskSaveRequest;
import edu.bjfu.senzhi.backend.module.taskplan.entity.FieldTask;
import edu.bjfu.senzhi.backend.module.taskplan.entity.SurveySite;
import edu.bjfu.senzhi.backend.module.taskplan.mapper.SurveySiteMapper;
import edu.bjfu.senzhi.backend.module.taskplan.mapper.TaskMapper;
import edu.bjfu.senzhi.backend.module.taskplan.service.TaskPlanService;
import edu.bjfu.senzhi.backend.module.taskplan.vo.SurveySiteVO;
import edu.bjfu.senzhi.backend.module.taskplan.vo.TaskPlanVO;
import edu.bjfu.senzhi.backend.module.workarea.entity.WorkArea;
import edu.bjfu.senzhi.backend.module.workarea.mapper.WorkAreaMapper;
import edu.bjfu.senzhi.backend.module.workarea.support.GeoBoundarySupport;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 任务计划业务层。
 *
 * <p>答辩重点：本类是最能体现业务规则的地方。
 * 创建任务、校验计划、发布快照、重新分派和取消都在这里完成。</p>
 */
@Service
public class TaskPlanServiceImpl implements TaskPlanService {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Set<String> EXECUTION_TYPES = set("GROUND", "UAV");
    private static final Set<String> PRIORITIES = set("LOW", "NORMAL", "HIGH", "URGENT");
    private static final Set<String> SITE_TYPES = set("POINT", "LINE");

    private final TaskMapper taskMapper;
    private final SurveySiteMapper siteMapper;
    private final ProjectMapper projectMapper;
    private final WorkAreaMapper areaMapper;
    private final OrgMemberMapper memberMapper;
    private final NotificationService notificationService;
    private final BizHistoryService history;

    public TaskPlanServiceImpl(TaskMapper taskMapper,
                               SurveySiteMapper siteMapper,
                               ProjectMapper projectMapper,
                               WorkAreaMapper areaMapper,
                               OrgMemberMapper memberMapper,
                               NotificationService notificationService, BizHistoryService history) {
        this.taskMapper = taskMapper;
        this.siteMapper = siteMapper;
        this.projectMapper = projectMapper;
        this.areaMapper = areaMapper;
        this.memberMapper = memberMapper;
        this.notificationService = notificationService;
        this.history = history;
    }

    @Override
    public PageResult<TaskPlanVO> page(TaskQuery query, OrgAccessScope scope) {
        TaskQuery q = query == null ? new TaskQuery() : query;
        if (q.getProjectId() != null) {
            FieldProject project = requireProject(q.getProjectId());
            if (!scope.canReadOrg(project.getOrgId())) {
                throw new BizException(ErrorCode.FORBIDDEN, "无权查询其他单位的任务");
            }
        }
        Long assignedUserId = !scope.isGlobalAdmin() && !scope.isOrgManager()
                ? scope.getUserId() : null;
        long total = taskMapper.countPage(
                q, scope.getOrgIds(), scope.isGlobalAdmin(), assignedUserId);
        if (total == 0) {
            return PageResult.of(Collections.<TaskPlanVO>emptyList(), 0L,
                    q.getSafePage(), q.getSafePageSize());
        }
        int page = q.resolveValidPage(total);
        q.setPage(page);
        List<TaskPlanVO> rows = taskMapper.selectPage(
                q, scope.getOrgIds(), scope.isGlobalAdmin(), assignedUserId);
        decorate(rows);
        return PageResult.of(rows, total, page, q.getSafePageSize());
    }

    @Override
    public TaskPlanVO detail(Long id, OrgAccessScope scope) {
        TaskPlanVO vo = taskMapper.selectDetail(id);
        if (vo == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "任务不存在或已删除");
        }
        requireTaskRead(vo, scope);
        vo.setSites(siteMapper.selectVOsByTask(id));
        decorate(Collections.singletonList(vo));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(TaskSaveRequest request, OrgAccessScope scope) {
        FieldProject project = requireProject(request.getProjectId());
        requireManage(project.getOrgId(), scope);
        FieldTask task = new FieldTask();
        task.setOrgId(project.getOrgId());
        applyRequest(task, request, project);
        task.setStatus("DRAFT");
        task.setCancelReason(null);
        try {
            taskMapper.insert(task);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.CONFLICT, "同一单位内任务编号已存在");
        }
        replaceSites(task, request.getSites());
        recordHistory(task, null, "DRAFT", scope, HistoryReason.ADMIN_CHANGE);
        return task.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TaskSaveRequest request, OrgAccessScope scope) {
        FieldTask existing = requireEditableTask(id);
        requireManage(existing.getOrgId(), scope);
        FieldProject project = requireProject(request.getProjectId());
        if (!existing.getOrgId().equals(project.getOrgId())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "任务不能跨单位移动");
        }
        applyRequest(existing, request, project);
        existing.setId(id);
        try {
            if (taskMapper.update(existing) == 0) {
                throw new BizException(ErrorCode.CONFLICT, "任务已发布或状态已变化，不能修改");
            }
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.CONFLICT, "同一单位内任务编号已存在");
        }
        replaceSites(existing, request.getSites());
    }

    /**
     * 发布任务。
     *
     * <p>这是一个完整业务事务，执行顺序如下：
     * 1. 必须是未发布草稿；
     * 2. 当前用户必须能管理该单位；
     * 3. 读取计划点、作业区和分区；
     * 4. 校验时间、人员、点位和无人机计划；
     * 5. 生成 V1/V2... 版本和 JSON 快照；
     * 6. 条件更新数据库；
     * 7. 给执行人员发通知；
     * 8. 返回任务详情。</p>
     *
     * <p>@Transactional 表示第 6、7 步只要任意一步失败，整个发布操作都会回滚。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskPlanVO publish(Long id, OrgAccessScope scope) {
        FieldTask task = requireEditableTask(id);
        requireManage(task.getOrgId(), scope);
        List<SurveySite> sites = siteMapper.selectByTask(id);
        WorkArea area = requireArea(task.getWorkAreaId(), task.getProjectId(), task.getOrgId());
        WorkArea selected = requireSelectedScope(task, area);
        validateForPublish(task, selected, sites);
        String version = nextVersion(task.getSnapshotVersion());
        String planJson = buildSnapshot(task, area, selected, sites, version);
        if (taskMapper.publish(id, version, planJson, scope.getUserId()) == 0) {
            throw new BizException(ErrorCode.CONFLICT, "任务已被发布或状态发生变化");
        }
        recordHistory(task, "DRAFT", "PENDING_ACCEPT", scope, HistoryReason.ASSIGN);
        notifyTask(task.getExecutorId(), "新任务已发布",
                "任务“" + task.getName() + "”（" + task.getTaskNo()
                        + "）已发布，请查看计划并确认接收。", id);
        return detail(id, scope);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskPlanVO reassign(Long id, TaskReassignRequest request, OrgAccessScope scope) {
        FieldTask task = taskMapper.selectByIdForUpdate(id);
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "任务不存在或已删除");
        }
        requireManage(task.getOrgId(), scope);
        if (!canReassign(task)) {
            throw new BizException(ErrorCode.CONFLICT, "只有待接收或待开始的任务可以重新分派");
        }
        if (request == null || request.getExecutorId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "新执行人员不能为空");
        }
        if (request.getExecutorId().equals(task.getExecutorId())) {
            throw new BizException(ErrorCode.CONFLICT, "新执行人员与当前执行人员相同");
        }
        String reason = requiredReason(request.getReason(), "重新分派原因");
        validateMember(task.getOrgId(), request.getExecutorId(), "新执行人员");
        Long previousExecutorId = task.getExecutorId();
        if (taskMapper.reassign(id, request.getExecutorId()) == 0) {
            throw new BizException(ErrorCode.CONFLICT, "任务状态已变化，请刷新后重试");
        }
        recordHistory(task, task.getStatus(), "PENDING_ACCEPT", scope, HistoryReason.ASSIGN);
        if (previousExecutorId != null) {
            notifyTask(previousExecutorId, "任务已重新分派",
                    "任务“" + task.getName() + "”已改派给其他人员。原因：" + reason, id);
        }
        notifyTask(request.getExecutorId(), "收到新任务",
                "任务“" + task.getName() + "”（" + task.getTaskNo()
                        + "）已分派给你，请确认接收。原因：" + reason, id);
        return detail(id, scope);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskPlanVO cancel(Long id, String reason, OrgAccessScope scope) {
        FieldTask task = taskMapper.selectByIdForUpdate(id);
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "任务不存在或已删除");
        }
        requireManage(task.getOrgId(), scope);
        if (!canCancel(task)) {
            throw new BizException(ErrorCode.CONFLICT,
                    "只有草稿、待接收或待开始的任务可以取消");
        }
        String safeReason = requiredReason(reason, "取消原因");
        if (taskMapper.cancel(id, safeReason) == 0) {
            throw new BizException(ErrorCode.CONFLICT, "任务状态已变化，请刷新后重试");
        }
        recordHistory(task, task.getStatus(), "CANCELLED", scope, HistoryReason.CANCEL);
        notifyTask(task.getExecutorId(), "任务已取消",
                "任务“" + task.getName() + "”（" + task.getTaskNo()
                        + "）已取消。原因：" + safeReason, id);
        return detail(id, scope);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, OrgAccessScope scope) {
        FieldTask task = taskMapper.selectById(id);
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "任务不存在或已删除");
        }
        requireManage(task.getOrgId(), scope);
        if (!"DRAFT".equals(task.getStatus()) || task.getSnapshotVersion() != null) {
            throw new BizException(ErrorCode.CONFLICT, "只有未发布草稿任务可以删除");
        }
        siteMapper.markDeletedByTask(id);
        taskMapper.markDeleted(id);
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
                result.addFailure(null, null, "任务ID为空");
                continue;
            }
            FieldTask task = taskMapper.selectById(id);
            if (task == null) {
                result.addFailure(id, null, "任务不存在或已删除");
            } else if (!scope.canManageOrg(task.getOrgId())) {
                result.addFailure(id, task.getName(), "无权删除其他单位的任务");
            } else if (!"DRAFT".equals(task.getStatus()) || task.getSnapshotVersion() != null) {
                result.addFailure(id, task.getName(), "只有未发布草稿可以删除");
            } else {
                siteMapper.markDeletedByTask(id);
                if (taskMapper.markDeleted(id) > 0) {
                    result.addSuccess();
                } else {
                    result.addFailure(id, task.getName(), "删除失败");
                }
            }
        }
        return result;
    }

    // 角色按本业务的实际授权分支选择，不从请求体读取。
    private void recordHistory(FieldTask task, String oldStatus, String newStatus,
                               OrgAccessScope scope, HistoryReason reason) {
        LoginUser user = AuthContext.requireLoginUser();
        RoleCode role;
        if (scope.isGlobalAdmin()) {
            role = user.isSuperAdmin() ? RoleCode.SUPER_ADMIN : RoleCode.SYS_ADMIN;
        } else {
            role = RoleCode.ORG_ADMIN;
        }
        history.record("TASK", task.getId(), oldStatus, newStatus, role,
                task.getOrgId(), task.getOrgId(), reason);
    }

    private void applyRequest(FieldTask task, TaskSaveRequest request, FieldProject project) {
        if (!"ACTIVE".equals(project.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "所属项目已归档，不能维护任务");
        }
        String taskNo = request.getTaskNo().trim().toUpperCase(Locale.ROOT);
        FieldTask sameNo = taskMapper.selectByTaskNo(project.getOrgId(), taskNo);
        if (sameNo != null && (task.getId() == null || !task.getId().equals(sameNo.getId()))) {
            throw new BizException(ErrorCode.CONFLICT, "同一单位内任务编号已存在");
        }
        String executionType = request.getExecutionType().trim().toUpperCase(Locale.ROOT);
        if (!EXECUTION_TYPES.contains(executionType)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "执行方式必须为 GROUND 或 UAV");
        }
        String priority = request.getPriority() == null || request.getPriority().trim().isEmpty()
                ? "NORMAL" : request.getPriority().trim().toUpperCase(Locale.ROOT);
        if (!PRIORITIES.contains(priority)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "任务优先级不合法");
        }
        if (request.getStartAt() != null && request.getEndAt() != null
                && !request.getStartAt().isBefore(request.getEndAt())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "任务开始时间必须早于结束时间");
        }
        validateMember(project.getOrgId(), request.getLeaderId(), "任务负责人");
        validateMember(project.getOrgId(), request.getExecutorId(), "执行人员");

        WorkArea area = requireArea(
                request.getWorkAreaId(), project.getId(), project.getOrgId());
        WorkArea selected = resolveSelectedScope(area, request.getZoneId());
        String boundaryJson = request.getTaskBoundaryJson() == null
                || request.getTaskBoundaryJson().trim().isEmpty()
                ? null : GeoBoundarySupport.normalizePolygon(request.getTaskBoundaryJson());
        String surveyArea = request.getSurveyAreaJson() == null
                || request.getSurveyAreaJson().trim().isEmpty()
                ? null : GeoBoundarySupport.normalizePolygon(request.getSurveyAreaJson());
        String route = request.getPlannedRouteJson() == null
                || request.getPlannedRouteJson().trim().isEmpty()
                ? null : GeoBoundarySupport.normalizeLineString(request.getPlannedRouteJson());
        if (boundaryJson != null) {
            requireContained(selected, boundaryJson, "任务执行范围越出所选作业区/分区");
        }
        if (surveyArea != null) {
            requireContained(selected, surveyArea, "无人机普查区域越出所选作业区/分区");
        }
        if (route != null) {
            String containerJson = surveyArea == null ? boundaryJson : surveyArea;
            if (containerJson != null
                    && !GeoBoundarySupport.lineInside(route, polygonArea(containerJson))) {
                throw new BizException(ErrorCode.BAD_REQUEST, "无人机计划样线越出普查区域");
            }
        }

        task.setTaskNo(taskNo);
        task.setProjectId(project.getId());
        task.setOrgId(project.getOrgId());
        task.setWorkAreaId(area.getId());
        task.setZoneId(request.getZoneId());
        task.setName(request.getName().trim());
        task.setExecutionType(executionType);
        task.setTargetSpecies(trimToNull(request.getTargetSpecies()));
        task.setObjective(trimToNull(request.getObjective()));
        task.setPriority(priority);
        task.setLeaderId(request.getLeaderId());
        task.setExecutorId(request.getExecutorId());
        task.setStartAt(request.getStartAt());
        task.setEndAt(request.getEndAt());
        task.setMaterialRequirement(trimToNull(request.getMaterialRequirement()));
        task.setTaskBoundaryJson(boundaryJson);
        task.setSurveyAreaJson(surveyArea);
        if (request.getTakeoffLng() != null || request.getTakeoffLat() != null) {
            GeoBoundarySupport.validateCoordinate(request.getTakeoffLng(), request.getTakeoffLat());
            if (!GeoBoundarySupport.containsPoint(
                    selected, request.getTakeoffLng(), request.getTakeoffLat())) {
                throw new BizException(ErrorCode.BAD_REQUEST, "无人机起降点越出授权作业区");
            }
            task.setTakeoffLng(GeoBoundarySupport.scale6(request.getTakeoffLng()));
            task.setTakeoffLat(GeoBoundarySupport.scale6(request.getTakeoffLat()));
        } else {
            task.setTakeoffLng(null);
            task.setTakeoffLat(null);
        }
        task.setPlannedRouteJson(route);
        task.setImageRequirement(trimToNull(request.getImageRequirement()));
    }

    private void replaceSites(FieldTask task, List<TaskSaveRequest.SiteRequest> requests) {
        siteMapper.markDeletedByTask(task.getId());
        if (requests == null || requests.isEmpty()) {
            return;
        }
        WorkArea area = requireArea(task.getWorkAreaId(), task.getProjectId(), task.getOrgId());
        WorkArea selected = requireSelectedScope(task, area);
        Set<Integer> sequences = new HashSet<Integer>();
        int index = 0;
        for (TaskSaveRequest.SiteRequest request : requests) {
            index++;
            if (request == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "计划点不能为空");
            }
            int seqNo = request.getSeqNo() == null ? index : request.getSeqNo();
            if (seqNo < 1 || !sequences.add(seqNo)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "计划点顺序必须为唯一正整数");
            }
            String siteType = request.getSiteType() == null || request.getSiteType().trim().isEmpty()
                    ? "POINT" : request.getSiteType().trim().toUpperCase(Locale.ROOT);
            if (!SITE_TYPES.contains(siteType)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "计划点类型必须为 POINT 或 LINE");
            }
            if ("GROUND".equals(task.getExecutionType()) && !"POINT".equals(siteType)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "地面走查计划必须是点位");
            }
            BigDecimal radius = request.getRadiusM() == null
                    ? new BigDecimal("50") : request.getRadiusM();
            if (radius.compareTo(new BigDecimal("30")) < 0
                    || radius.compareTo(new BigDecimal("300")) > 0) {
                throw new BizException(ErrorCode.BAD_REQUEST, "计划点到达半径必须在30至300米之间");
            }
            int photos = request.getMinPhotoCount() == null ? 0 : request.getMinPhotoCount();
            if (photos < 0 || photos > 20) {
                throw new BizException(ErrorCode.BAD_REQUEST, "最低照片数必须在0至20张之间");
            }
            SurveySite site = new SurveySite();
            site.setTaskId(task.getId());
            site.setSeqNo(seqNo);
            site.setName(request.getName().trim());
            site.setSiteType(siteType);
            site.setRadiusM(radius.setScale(2, RoundingMode.HALF_UP));
            site.setRequiredFlag(Boolean.FALSE.equals(request.getRequired()) ? 0 : 1);
            site.setMinPhotoCount(photos);
            site.setHabitat(trimToNull(request.getHabitat()));
            site.setDescription(trimToNull(request.getDescription()));
            if ("POINT".equals(siteType)) {
                GeoBoundarySupport.validateCoordinate(request.getLng(), request.getLat());
                requireInsideTaskRange(task, selected, request.getLng(), request.getLat(),
                        "计划点越出任务执行范围");
                site.setLng(GeoBoundarySupport.scale6(request.getLng()));
                site.setLat(GeoBoundarySupport.scale6(request.getLat()));
                site.setLineJson(null);
            } else {
                String line = GeoBoundarySupport.normalizeLineString(request.getLineJson());
                WorkArea taskBoundary = task.getTaskBoundaryJson() == null
                        ? selected : polygonArea(task.getTaskBoundaryJson());
                if (!GeoBoundarySupport.lineInside(line, taskBoundary)) {
                    throw new BizException(ErrorCode.BAD_REQUEST, "样线越出任务执行范围");
                }
                site.setLng(null);
                site.setLat(null);
                site.setLineJson(line);
            }
            siteMapper.insert(site);
        }
    }

    private void validateForPublish(FieldTask task, WorkArea selected, List<SurveySite> sites) {
        if (task.getStartAt() == null || task.getEndAt() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "发布前必须填写任务起止时间");
        }
        if (!task.getStartAt().isBefore(task.getEndAt())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "任务开始时间必须早于结束时间");
        }
        if (task.getExecutorId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "发布前必须指定执行人员");
        }
        validateMember(task.getOrgId(), task.getExecutorId(), "执行人员");
        if (task.getLeaderId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "发布前必须指定任务负责人");
        }
        validateMember(task.getOrgId(), task.getLeaderId(), "任务负责人");
        if (task.getMaterialRequirement() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "发布前必须填写材料要求");
        }
        if (task.getTaskBoundaryJson() != null) {
            requireContained(selected, task.getTaskBoundaryJson(), "任务执行范围越出授权区域");
        }
        if ("GROUND".equals(task.getExecutionType())) {
            if (sites == null || sites.isEmpty()) {
                throw new BizException(ErrorCode.BAD_REQUEST, "地面任务至少需要1个计划走查点");
            }
            for (SurveySite site : sites) {
                if (!"POINT".equals(site.getSiteType())
                        || site.getLng() == null || site.getLat() == null) {
                    throw new BizException(ErrorCode.BAD_REQUEST, "地面任务计划点必须包含坐标");
                }
                requireInsideTaskRange(task, selected, site.getLng(), site.getLat(),
                        "计划点越出任务执行范围");
            }
        } else {
            if (task.getSurveyAreaJson() == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "无人机任务必须设置普查区域");
            }
            if (task.getTakeoffLng() == null || task.getTakeoffLat() == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "无人机任务必须设置起降点");
            }
            if (!GeoBoundarySupport.containsPoint(
                    selected, task.getTakeoffLng(), task.getTakeoffLat())) {
                throw new BizException(ErrorCode.BAD_REQUEST, "无人机起降点越出授权区域");
            }
            if (task.getPlannedRouteJson() == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "无人机任务必须设置计划样线");
            }
            WorkArea survey = polygonArea(task.getSurveyAreaJson());
            if (!GeoBoundarySupport.lineInside(task.getPlannedRouteJson(), survey)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "无人机样线越出普查区域");
            }
        }
    }

    /**
     * 生成发布快照。
     *
     * <p>快照就是“把发布这一刻的完整计划复制一份”。以后区域或任务表发生变化，
     * 已发布任务仍能根据快照还原。快照最终保存到 field_task.plan_json。</p>
     */
    private String buildSnapshot(FieldTask task, WorkArea area, WorkArea selected,
                                 List<SurveySite> sites, String version) {
        try {
            ObjectNode root = JSON.createObjectNode();
            root.put("taskId", task.getId());
            root.put("taskNo", task.getTaskNo());
            root.put("version", version);
            root.put("snapshotAt", LocalDateTime.now().toString());
            root.put("projectId", task.getProjectId());
            root.put("orgId", task.getOrgId());
            root.put("workAreaId", task.getWorkAreaId());
            if (task.getZoneId() == null) {
                root.putNull("zoneId");
            } else {
                root.put("zoneId", task.getZoneId());
            }
            root.put("executionType", task.getExecutionType());
            root.put("name", task.getName());
            root.put("targetSpecies", task.getTargetSpecies());
            root.put("objective", task.getObjective());
            root.put("priority", task.getPriority());
            root.put("leaderId", task.getLeaderId());
            root.put("executorId", task.getExecutorId());
            root.put("startAt", task.getStartAt().toString());
            root.put("endAt", task.getEndAt().toString());
            root.put("materialRequirement", task.getMaterialRequirement());
            root.put("imageRequirement", task.getImageRequirement());

            ObjectNode areaNode = JSON.createObjectNode();
            areaNode.put("id", area.getId());
            areaNode.put("name", area.getName());
            areaNode.put("areaType", area.getAreaType());
            areaNode.put("version", area.getVersion());
            areaNode.put("boundaryJson", area.getBoundaryJson());
            areaNode.put("centerLng", area.getCenterLng());
            areaNode.put("centerLat", area.getCenterLat());
            areaNode.put("radiusM", area.getRadiusM());
            root.set("workArea", areaNode);

            ObjectNode selectedNode = JSON.createObjectNode();
            selectedNode.put("id", selected.getId());
            selectedNode.put("name", selected.getName());
            selectedNode.put("areaType", selected.getAreaType());
            selectedNode.put("version", selected.getVersion());
            selectedNode.put("boundaryJson", selected.getBoundaryJson());
            selectedNode.put("centerLng", selected.getCenterLng());
            selectedNode.put("centerLat", selected.getCenterLat());
            selectedNode.put("radiusM", selected.getRadiusM());
            root.set("executionRange", selectedNode);

            putJson(root, "taskBoundary", task.getTaskBoundaryJson());
            putJson(root, "surveyArea", task.getSurveyAreaJson());
            putJson(root, "plannedRoute", task.getPlannedRouteJson());
            if (task.getTakeoffLng() == null) {
                root.putNull("takeoffLng");
                root.putNull("takeoffLat");
            } else {
                root.put("takeoffLng", task.getTakeoffLng());
                root.put("takeoffLat", task.getTakeoffLat());
            }

            ArrayNode siteArray = JSON.createArrayNode();
            for (SurveySite site : sites) {
                ObjectNode node = siteArray.addObject();
                node.put("id", site.getId());
                node.put("seqNo", site.getSeqNo());
                node.put("name", site.getName());
                node.put("siteType", site.getSiteType());
                node.put("lng", site.getLng());
                node.put("lat", site.getLat());
                node.put("lineJson", site.getLineJson());
                node.put("required", Integer.valueOf(1).equals(site.getRequiredFlag()));
                node.put("radiusM", site.getRadiusM());
                node.put("minPhotoCount", site.getMinPhotoCount());
                node.put("habitat", site.getHabitat());
                node.put("description", site.getDescription());
            }
            root.set("sites", siteArray);
            return JSON.writeValueAsString(root);
        } catch (Exception e) {
            if (e instanceof BizException) {
                throw (BizException) e;
            }
            throw new BizException(ErrorCode.INTERNAL_ERROR, "任务快照生成失败");
        }
    }

    private void putJson(ObjectNode root, String field, String json) {
        if (json == null) {
            root.putNull(field);
            return;
        }
        try {
            root.set(field, JSON.readTree(json));
        } catch (Exception e) {
            throw new BizException(ErrorCode.BAD_REQUEST, field + " 不是合法 JSON");
        }
    }

    private String nextVersion(String current) {
        if (current == null || current.trim().isEmpty()) {
            return "V1";
        }
        String digits = current.replaceAll("[^0-9]", "");
        try {
            return "V" + (Integer.parseInt(digits) + 1);
        } catch (NumberFormatException e) {
            return current + "-1";
        }
    }

    private FieldTask requireEditableTask(Long id) {
        FieldTask task = taskMapper.selectById(id);
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "任务不存在或已删除");
        }
        if (!isUnpublishedDraft(task)) {
            throw new BizException(ErrorCode.CONFLICT, "只有未发布草稿任务可以编辑或发布");
        }
        return task;
    }

    /**
     * 是否仍是可以编辑的草稿。
     * 把复杂条件拆成方法，答辩时只需读方法名就能理解。
     */
    private boolean isUnpublishedDraft(FieldTask task) {
        return "DRAFT".equals(task.getStatus())
                && task.getSnapshotVersion() == null;
    }

    /** 只有任务还没开始执行时，才允许改派执行人员。 */
    private boolean canReassign(FieldTask task) {
        return "PENDING_ACCEPT".equals(task.getStatus())
                || "PENDING_START".equals(task.getStatus());
    }

    /** 任务开始执行后不能直接取消，必须走验收或补正流程。 */
    private boolean canCancel(FieldTask task) {
        return "DRAFT".equals(task.getStatus())
                || "PENDING_ACCEPT".equals(task.getStatus())
                || "PENDING_START".equals(task.getStatus());
    }

    private FieldProject requireProject(Long id) {
        FieldProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "所属项目不存在");
        }
        return project;
    }

    private WorkArea requireArea(Long areaId, Long projectId, Long orgId) {
        WorkArea area = areaMapper.selectById(areaId);
        if (area == null || !projectId.equals(area.getProjectId())
                || !orgId.equals(area.getOrgId())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "作业区必须属于同一项目和单位");
        }
        if (!"ACTIVE".equals(area.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "作业区已停用，不能创建任务");
        }
        return area;
    }

    private WorkArea resolveSelectedScope(WorkArea area, Long zoneId) {
        if (zoneId == null) {
            return area;
        }
        WorkArea zone = areaMapper.selectById(zoneId);
        if (zone == null || !area.getId().equals(zone.getParentId())
                || !area.getProjectId().equals(zone.getProjectId())
                || !area.getOrgId().equals(zone.getOrgId())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "所选分区不属于该作业区");
        }
        if (!"ACTIVE".equals(zone.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "所选分区已停用");
        }
        return zone;
    }

    private WorkArea requireSelectedScope(FieldTask task, WorkArea area) {
        return resolveSelectedScope(area, task.getZoneId());
    }

    private WorkArea polygonArea(String boundaryJson) {
        WorkArea area = new WorkArea();
        area.setStatus("ACTIVE");
        area.setAreaType("POLYGON");
        area.setBoundaryJson(boundaryJson);
        return area;
    }

    private void requireContained(WorkArea outer, String innerJson, String message) {
        WorkArea inner = new WorkArea();
        inner.setAreaType("POLYGON");
        inner.setStatus("ACTIVE");
        inner.setBoundaryJson(innerJson);
        if (!GeoBoundarySupport.contains(outer, inner)) {
            throw new BizException(ErrorCode.BAD_REQUEST, message);
        }
    }

    private void requireInsideTaskRange(FieldTask task, WorkArea selected,
                                        BigDecimal lng, BigDecimal lat, String message) {
        WorkArea container = task.getTaskBoundaryJson() == null
                ? selected : polygonArea(task.getTaskBoundaryJson());
        if (!GeoBoundarySupport.containsPoint(container, lng, lat)) {
            throw new BizException(ErrorCode.BAD_REQUEST, message);
        }
    }

    private void validateMember(Long orgId, Long userId, String label) {
        if (userId != null && memberMapper.selectActiveByOrgAndUser(orgId, userId) == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, label + "必须属于该单位的有效成员");
        }
    }

    private String requiredReason(String reason, String label) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, label + "不能为空");
        }
        String value = reason.trim();
        if (value.length() > 500) {
            throw new BizException(ErrorCode.BAD_REQUEST, label + "不能超过500个字符");
        }
        return value;
    }

    private void notifyTask(Long recipientId, String title, String content, Long taskId) {
        if (recipientId == null) {
            return;
        }
        notificationService.send(recipientId, "FIELD_TASK", title, content,
                "FIELD_TASK", taskId, "#/field/tasks/" + taskId);
    }

    private void requireTaskRead(TaskPlanVO task, OrgAccessScope scope) {
        if (scope.isGlobalAdmin()
                || (scope.isOrgManager() && scope.canReadOrg(task.getOrgId()))) {
            return;
        }
        if (!scope.getUserId().equals(task.getExecutorId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权查看未分派给本人的任务");
        }
    }

    private void requireManage(Long orgId, OrgAccessScope scope) {
        if (!scope.canManageOrg(orgId)) {
            throw new BizException(ErrorCode.FORBIDDEN,
                    "只有本单位管理者或系统管理员可以维护和发布任务");
        }
    }

    private void decorate(List<TaskPlanVO> rows) {
        for (TaskPlanVO row : rows) {
            row.setExecutionTypeName("GROUND".equals(row.getExecutionType())
                    ? "地面走查" : "无人机巡查");
            row.setPriorityName(priorityName(row.getPriority()));
            row.setStatusName(statusName(row.getStatus()));
        }
    }

    private String priorityName(String priority) {
        return "LOW".equals(priority) ? "低"
                : "NORMAL".equals(priority) ? "普通"
                : "HIGH".equals(priority) ? "高"
                : "URGENT".equals(priority) ? "紧急" : priority;
    }

    private String statusName(String status) {
        return "DRAFT".equals(status) ? "草稿"
                : "PENDING_ACCEPT".equals(status) ? "待接收"
                : "PENDING_START".equals(status) ? "待开始"
                : "IN_PROGRESS".equals(status) ? "进行中"
                : "PENDING_ACCEPTANCE".equals(status) ? "待验收"
                : "COMPLETED".equals(status) ? "已完成"
                : "NEED_FIX".equals(status) ? "需补正"
                : "CANCELLED".equals(status) ? "已取消" : status;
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
