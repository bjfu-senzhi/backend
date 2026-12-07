package edu.bjfu.senzhi.backend.module.export.service;

import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.export.dto.FieldDataset;
import edu.bjfu.senzhi.backend.module.export.dto.FieldReportQuery;
import edu.bjfu.senzhi.backend.module.export.dto.FieldScope;
import edu.bjfu.senzhi.backend.module.export.mapper.FieldReportMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class FieldReportService {
    private final FieldReportMapper mapper;

    public FieldReportService(FieldReportMapper mapper) { this.mapper = mapper; }

    private FieldScope scope(FieldReportQuery query) {
        if (query.getFromDate() != null && query.getToDate() != null && query.getFromDate().isAfter(query.getToDate())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "开始日期不能晚于结束日期");
        }
        if (query.getExecutionType() != null && !query.getExecutionType().matches("GROUND|UAV")) {
            throw new BizException(ErrorCode.BAD_REQUEST, "执行方式应为 GROUND 或 UAV");
        }
        return FieldScope.current();
    }

    public Map<String,Object> summary(FieldReportQuery query) {
        return mapper.summary(query, scope(query));
    }

    public Map<String,Object> page(FieldDataset kind, FieldReportQuery query) {
        FieldScope scope = scope(query);
        long total = mapper.count(query, scope, kind.name());
        int page = query.resolveValidPage(total);
        int size = query.getSafePageSize();
        List<Map<String,Object>> rows = mapper.rows(query, scope, kind.name(), size, (long)(page-1)*size);
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("columns", kind.getColumns());
        result.put("page", PageResult.of(rows, total, page, size));
        return result;
    }

    public Map<String,Object> plan(long taskId) {
        FieldReportQuery query = new FieldReportQuery();
        query.setTaskId(taskId);
        Map<String,Object> plan = mapper.plan(query, FieldScope.current());
        if (plan == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "任务不存在或不在权限范围内");
        }
        plan.put("canReview", truth(plan.get("canReview")));
        return plan;
    }

    public Map<String,Object> evidence(long taskId) {
        Map<String,Object> plan = plan(taskId);
        FieldReportQuery query = new FieldReportQuery();
        query.setTaskId(taskId);
        Map<String,Object> checks = mapper.readiness(query, FieldScope.current());
        List<String> blockers = new ArrayList<>();
        if (plan.get("version") == null || plan.get("planJson") == null) blockers.add("缺少已发布的计划快照");
        if (positive(checks, "pendingExceptions")) blockers.add("存在待处理的定位例外");
        if ("UAV".equals(plan.get("executionType"))) {
            if (!positive(checks, "flights")) blockers.add("当前计划版本没有架次");
            if (positive(checks, "incompleteFlights")) blockers.add("架次缺少已提交状态、有效起止时间、原始影像或现场总结");
        } else {
            if (!positive(checks, "plannedSites")) blockers.add("缺少计划点位");
            if (!positive(checks, "observedSites")) blockers.add("缺少当前计划版本的已提交点位观察");
            if (positive(checks, "missingSites")) blockers.add("必到点尚未核验或照片材料不足");
        }
        plan.put("checks", checks);
        plan.put("blockers", blockers);
        plan.put("usedException", positive(checks, "exceptionsUsed"));
        return plan;
    }

    private static boolean positive(Map<String,Object> map, String key) {
        return ((Number)map.get(key)).longValue() > 0;
    }

    private static boolean truth(Object value) {
        return Boolean.TRUE.equals(value) || (value instanceof Number && ((Number)value).intValue() == 1);
    }

    public void csv(FieldDataset kind, FieldReportQuery query, Writer out) throws IOException {
        FieldScope scope = scope(query);
        // Read every page in the same transaction so the download has a consistent snapshot.
        int chunk = 500;
        long offset = 0;
        List<Map<String,Object>> batch;
        do {
            batch = mapper.rows(query, scope, kind.name(), chunk, offset);
            if (offset == 0) {
                out.write('﻿');
                writeCsvRow(out, kind.getColumns().values());
            }
            for (Map<String,Object> row : batch) {
                List<Object> values = new ArrayList<>();
                for (String key : kind.getColumns().keySet()) values.add(row.get(key));
                writeCsvRow(out, values);
            }
            offset += batch.size();
        } while (batch.size() == chunk);
    }

    static void writeCsvRow(Writer out, Collection<?> cells) throws IOException {
        boolean first = true;
        for (Object cell : cells) {
            if (!first) out.write(',');
            first = false;
            String value = cell == null ? "" : cell.toString();
            String trimmed = value.trim();
            if (cell instanceof String && ((!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)
                    || value.startsWith("\t") || value.startsWith("\r") || value.startsWith("\n"))) value = "'" + value;
            out.write('"');
            out.write(value.replace("\"", "\"\""));
            out.write('"');
        }
        out.write("\r\n");
    }
}
