package edu.bjfu.senzhi.backend.module.knowledge.vo;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 图谱数据 VO：前端力导向图直接消费。
 */
public class GraphVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long centerEntityId;
    private String centerName;
    private List<Node> nodes = new ArrayList<>();
    private List<Edge> edges = new ArrayList<>();
    private int nodeCount;
    private int edgeCount;

    public static class Node implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 唯一键：类型-ID，避免不同表主键重复。 */
        private String id;
        private String label;
        private String entityType;
        private Long entityId;
        private Long refId;
        private Integer size;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }

        public String getEntityType() { return entityType; }
        public void setEntityType(String entityType) { this.entityType = entityType; }

        public Long getEntityId() { return entityId; }
        public void setEntityId(Long entityId) { this.entityId = entityId; }

        public Long getRefId() { return refId; }
        public void setRefId(Long refId) { this.refId = refId; }

        public Integer getSize() { return size; }
        public void setSize(Integer size) { this.size = size; }
    }

    public static class Edge implements Serializable {
        private static final long serialVersionUID = 1L;
        private String source;
        private String target;
        private String predicate;
        private String label;
        private Integer weight;

        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }

        public String getTarget() { return target; }
        public void setTarget(String target) { this.target = target; }

        public String getPredicate() { return predicate; }
        public void setPredicate(String predicate) { this.predicate = predicate; }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }

        public Integer getWeight() { return weight; }
        public void setWeight(Integer weight) { this.weight = weight; }
    }

    public Long getCenterEntityId() { return centerEntityId; }
    public void setCenterEntityId(Long centerEntityId) { this.centerEntityId = centerEntityId; }

    public String getCenterName() { return centerName; }
    public void setCenterName(String centerName) { this.centerName = centerName; }

    public List<Node> getNodes() { return nodes; }
    public void setNodes(List<Node> nodes) { this.nodes = nodes; }

    public List<Edge> getEdges() { return edges; }
    public void setEdges(List<Edge> edges) { this.edges = edges; }

    public int getNodeCount() { return nodeCount; }
    public void setNodeCount(int nodeCount) { this.nodeCount = nodeCount; }

    public int getEdgeCount() { return edgeCount; }
    public void setEdgeCount(int edgeCount) { this.edgeCount = edgeCount; }
}
