package edu.bjfu.senzhi.backend.module.knowledge.service.impl;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.knowledge.entity.KgEntity;
import edu.bjfu.senzhi.backend.module.knowledge.entity.KgRelation;
import edu.bjfu.senzhi.backend.module.knowledge.mapper.KgEntityMapper;
import edu.bjfu.senzhi.backend.module.knowledge.mapper.KgRelationMapper;
import edu.bjfu.senzhi.backend.module.knowledge.service.KgGraphService;
import edu.bjfu.senzhi.backend.module.knowledge.vo.GraphVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 知识关系图谱实现（M3）。
 *
 * <p>节点与边全部来自 kg_entity / kg_relation，任何一条三元组新增后刷新页面即生效，
 * 不存在写死的图形数据。</p>
 */
@Service
public class KgGraphServiceImpl implements KgGraphService {

    private final KgEntityMapper entityMapper;
    private final KgRelationMapper relationMapper;

    public KgGraphServiceImpl(KgEntityMapper entityMapper, KgRelationMapper relationMapper) {
        this.entityMapper = entityMapper;
        this.relationMapper = relationMapper;
    }

    /** 关系英文码 → 中文标签。 */
    static String predicateText(String predicate) {
        if (predicate == null) {
            return "";
        }
        switch (predicate) {
            case "HABITAT": return "栖息于";
            case "FOOD": return "取食";
            case "CLASSIFY": return "属于分类";
            case "OBSERVED_AT": return "观测于";
            case "RELATED": return "相关物种";
            default: return predicate;
        }
    }

    @Override
    public GraphVO graphBySpecies(Long speciesId) {
        if (speciesId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "物种ID不能为空");
        }
        KgEntity species = entityMapper.selectByRefId("SPECIES", speciesId);
        if (species == null) {
            // 该物种还没有建立知识实体，返回空图，由前端提示"暂无关系数据"
            GraphVO empty = new GraphVO();
            empty.setNodeCount(0);
            empty.setEdgeCount(0);
            return empty;
        }
        return build(relationMapper.selectNeighbors(species.getId()), species);
    }

    @Override
    public GraphVO graphByEntity(Long entityId) {
        KgEntity center = entityMapper.selectById(entityId);
        if (center == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "知识实体不存在：" + entityId);
        }
        return build(relationMapper.selectNeighbors(entityId), center);
    }

    @Override
    public GraphVO graphGlobal() {
        return build(relationMapper.selectAllValid(), null);
    }

    /** 由三元组生成节点与边，节点按连接度计算大小。 */
    private GraphVO build(List<KgRelation> relations, KgEntity center) {
        GraphVO vo = new GraphVO();
        if (relations == null) {
            relations = new ArrayList<>();
        }

        Set<Long> ids = new LinkedHashSet<>();
        for (KgRelation r : relations) {
            ids.add(r.getSubjectId());
            ids.add(r.getObjectId());
        }
        if (center != null) {
            ids.add(center.getId());
        }

        Map<Long, KgEntity> entityMap = new HashMap<>();
        if (!ids.isEmpty()) {
            for (KgEntity e : entityMapper.selectByIds(new ArrayList<>(ids))) {
                entityMap.put(e.getId(), e);
            }
        }
        if (center != null) {
            entityMap.put(center.getId(), center);
            vo.setCenterEntityId(center.getId());
            vo.setCenterName(center.getName());
        }

        Map<String, GraphVO.Node> nodeMap = new LinkedHashMap<>();
        Map<String, Integer> degree = new HashMap<>();

        // 中心节点优先放入，前端渲染时位于视觉中心
        if (center != null) {
            GraphVO.Node n = toNode(center);
            n.setSize(46);
            nodeMap.put(n.getId(), n);
        }

        for (KgRelation r : relations) {
            KgEntity s = entityMap.get(r.getSubjectId());
            KgEntity o = entityMap.get(r.getObjectId());
            if (s == null || o == null) {
                continue;
            }
            GraphVO.Node sn = nodeMap.computeIfAbsent(nodeKey(s), k -> toNode(s));
            GraphVO.Node on = nodeMap.computeIfAbsent(nodeKey(o), k -> toNode(o));

            degree.merge(sn.getId(), 1, Integer::sum);
            degree.merge(on.getId(), 1, Integer::sum);

            GraphVO.Edge e = new GraphVO.Edge();
            e.setSource(sn.getId());
            e.setTarget(on.getId());
            e.setPredicate(r.getPredicate());
            e.setLabel(predicateText(r.getPredicate()));
            e.setWeight(r.getWeight() == null ? 1 : r.getWeight());
            vo.getEdges().add(e);
        }

        for (GraphVO.Node n : nodeMap.values()) {
            if (n.getSize() == null) {
                int d = degree.getOrDefault(n.getId(), 0);
                n.setSize(18 + Math.min(d, 10) * 3);
            }
        }

        vo.getNodes().addAll(nodeMap.values());
        vo.setNodeCount(vo.getNodes().size());
        vo.setEdgeCount(vo.getEdges().size());
        return vo;
    }

    private GraphVO.Node toNode(KgEntity e) {
        GraphVO.Node n = new GraphVO.Node();
        n.setId(nodeKey(e));
        n.setLabel(e.getName());
        n.setEntityType(e.getEntityType());
        n.setEntityId(e.getId());
        n.setRefId(e.getRefId());
        return n;
    }

    private String nodeKey(KgEntity e) {
        return e.getEntityType() + "-" + e.getId();
    }
}
