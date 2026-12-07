package edu.bjfu.senzhi.backend.module.taskplan.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.taskplan.mapper.TaskMapper;
import edu.bjfu.senzhi.backend.module.taskplan.service.SurveySiteReadService;
import edu.bjfu.senzhi.backend.module.taskplan.service.TaskReadService;
import edu.bjfu.senzhi.backend.module.taskplan.vo.SurveySiteVO;
import edu.bjfu.senzhi.backend.module.taskplan.vo.TaskExecutionSnapshot;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** M7 已发布任务快照的跨模块只读实现。 */
@Service
public class TaskReadServiceImpl implements TaskReadService, SurveySiteReadService {
    private static final ObjectMapper JSON = new ObjectMapper();

    private final TaskMapper taskMapper;

    public TaskReadServiceImpl(TaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    @Override
    public TaskExecutionSnapshot getPublishedTask(Long taskId) {
        TaskExecutionSnapshot snapshot = taskMapper.selectExecutionSnapshot(taskId);
        if (snapshot == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "任务未发布、已取消或不存在");
        }
        snapshot.setSites(parseSites(snapshot.getPlanJson()));
        return snapshot;
    }

    @Override
    public List<SurveySiteVO> listPublishedSites(Long taskId) {
        return getPublishedTask(taskId).getSites();
    }

    @Override
    public long countRequiredSites(Long taskId) {
        long count = 0L;
        for (SurveySiteVO site : listPublishedSites(taskId)) {
            if (Boolean.TRUE.equals(site.getRequired())) {
                count++;
            }
        }
        return count;
    }

    private List<SurveySiteVO> parseSites(String planJson) {
        if (planJson == null || planJson.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            JsonNode sites = JSON.readTree(planJson).path("sites");
            if (!sites.isArray()) {
                return Collections.emptyList();
            }
            List<SurveySiteVO> result = new ArrayList<SurveySiteVO>();
            for (JsonNode node : sites) {
                SurveySiteVO site = new SurveySiteVO();
                site.setId(longValue(node, "id"));
                site.setSeqNo(integerValue(node, "seqNo"));
                site.setName(textValue(node, "name"));
                site.setSiteType(textValue(node, "siteType"));
                site.setLng(decimalValue(node, "lng"));
                site.setLat(decimalValue(node, "lat"));
                site.setLineJson(textValue(node, "lineJson"));
                JsonNode required = node.get("required");
                site.setRequired(required == null || required.isNull()
                        ? Boolean.TRUE : required.asBoolean());
                site.setRadiusM(decimalValue(node, "radiusM"));
                site.setMinPhotoCount(integerValue(node, "minPhotoCount"));
                site.setHabitat(textValue(node, "habitat"));
                site.setDescription(textValue(node, "description"));
                result.add(site);
            }
            return result;
        } catch (Exception e) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "任务快照格式损坏");
        }
    }

    private String textValue(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private Long longValue(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asLong();
    }

    private Integer integerValue(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asInt();
    }

    private BigDecimal decimalValue(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.decimalValue();
    }
}
