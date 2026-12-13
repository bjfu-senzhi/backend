package edu.bjfu.senzhi.backend.module.overview.service;

import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.module.overview.dto.OverviewQuery;
import edu.bjfu.senzhi.backend.module.overview.dto.OverviewSampleQuery;
import edu.bjfu.senzhi.backend.module.overview.mapper.OverviewMapper;
import edu.bjfu.senzhi.backend.module.overview.vo.OverviewDashboardVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class OverviewService {
    private final OverviewMapper mapper;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public OverviewService(OverviewMapper mapper) {
        this.mapper = mapper;
    }

    // 所有概览功能仅向超级管理员开放。
    private void auth() {
        AuthContext.requireLoginUser();
        if (!AuthContext.isSuperAdmin()) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    private LocalDate parse(String value, LocalDate defaultDate, String name) {
        if (value == null || value.trim().isEmpty()) {
            return defaultDate;
        }
        try {
            return LocalDate.parse(value.trim(), DATE);
        } catch (DateTimeParseException e) {
            throw new BizException(ErrorCode.BAD_REQUEST, name + "格式应为 yyyy-MM-dd");
        }
    }

    // 统一日期、单位、区域和分类参数，所有查询使用相同的条件。
    private OverviewQuery norm(OverviewQuery q) {
        if (q == null) {
            q = new OverviewQuery();
        }
        LocalDate now = LocalDate.now();
        LocalDate start = parse(q.getStartDate(), now.minusDays(29), "开始日期");
        LocalDate end = parse(q.getEndDate(), now, "结束日期");
        if (start.isAfter(end) || ChronoUnit.DAYS.between(start, end) > 366) {
            throw new BizException(ErrorCode.BAD_REQUEST, "日期范围无效，且不能超过一年");
        }
        if ((q.getOrgId() != null && q.getOrgId() <= 0)
                || (q.getAreaId() != null && q.getAreaId() <= 0)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "单位或作业区ID不正确");
        }
        String type = q.getBioType();
        if (type == null || type.trim().isEmpty()) {
            type = "ALL";
        } else {
            type = type.trim().toUpperCase(Locale.ROOT);
        }
        if (!"ALL".equals(type) && !"ANIMAL".equals(type) && !"PLANT".equals(type)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "bioType仅支持ALL、ANIMAL、PLANT");
        }
        q.setStartDate(start.format(DATE));
        q.setEndDate(end.format(DATE));
        q.setBioType(type);
        return q;
    }

    private List<Map<String, Object>> safe(List<Map<String, Object>> rows) {
        if (rows == null) {
            return Collections.emptyList();
        }
        return rows;
    }

    @Transactional(readOnly = true)
    public OverviewDashboardVO dashboard(OverviewQuery in) {
        auth();
        OverviewQuery q = norm(in);
        Map<String, Object> summary = mapper.selectSummary(q);
        long total = mapper.countObservationDetails(q);
        int page = q.resolveValidPage(total);
        int size = q.getSafePageSize();
        long offset = (long) (page - 1) * size;

        OverviewDashboardVO result = new OverviewDashboardVO();
        result.setStartDate(q.getStartDate());
        result.setEndDate(q.getEndDate());
        result.setGeneratedAt(LocalDateTime.now().format(TIME));
        result.setSummary(summary);
        result.setTaskStatusStats(safe(mapper.selectTaskStatusStats(q)));
        result.setObservationTrend(safe(mapper.selectObservationTrend(q)));
        result.setSampleTypeStats(safe(mapper.selectSampleTypeStats(q)));
        // 原版本遗漏了这一步，导致 speciesSampleStats 始终为 null。
        result.setSpeciesSampleStats(safe(mapper.selectSpeciesSampleStats(q)));
        result.setMapPoints(safe(mapper.selectMapPoints(q)));
        result.setDetails(PageResult.of(mapper.selectObservationDetails(q, offset, size), total, page, size));
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterOptions(Long orgId) {
        auth();
        if (orgId != null && orgId <= 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "单位ID不正确");
        }
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("organizations", safe(mapper.selectOrganizations()));
        result.put("workAreas", safe(mapper.selectWorkAreas(orgId)));
        return result;
    }

    @Transactional(readOnly = true)
    public PageResult<Map<String, Object>> speciesSamples(Long id, OverviewSampleQuery in) {
        auth();
        // 0 是待鉴定样本的虚拟分组编号，不是数据库中的物种 ID。
        if (id == null || id < 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "物种ID不正确");
        }
        OverviewSampleQuery q = in;
        if (q == null) {
            q = new OverviewSampleQuery();
        }
        norm(q);
        String type = q.getSampleType();
        if (type != null && !type.trim().isEmpty()) {
            type = type.trim().toUpperCase(Locale.ROOT);
            if (!"IMAGE".equals(type) && !"AUDIO".equals(type)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "sampleType仅支持IMAGE或AUDIO");
            }
            q.setSampleType(type);
        } else {
            q.setSampleType(null);
        }
        long total = mapper.countSpeciesSamples(id, q);
        int page = q.resolveValidPage(total);
        int size = q.getSafePageSize();
        long offset = (long) (page - 1) * size;
        return PageResult.of(mapper.selectSpeciesSamples(id, q, offset, size), total, page, size);
    }
}
