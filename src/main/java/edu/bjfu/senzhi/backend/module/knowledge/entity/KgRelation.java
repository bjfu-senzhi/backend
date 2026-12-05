package edu.bjfu.senzhi.backend.module.knowledge.entity;

import java.time.LocalDateTime;

/**
 * 知识关系三元组，对应表 kg_relation（M3 独享写入）。
 *
 * <p>subjectId / objectId 均为 kg_entity.id；predicate 取值
 * HABITAT、FOOD、CLASSIFY、OBSERVED_AT、RELATED。</p>
 */
public class KgRelation {

    private Long id;
    private Long subjectId;
    private String predicate;
    private Long objectId;
    /** 关系强度，控制图谱连线粗细。 */
    private Integer weight;
    private String source;
    private Integer status;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }

    public String getPredicate() { return predicate; }
    public void setPredicate(String predicate) { this.predicate = predicate; }

    public Long getObjectId() { return objectId; }
    public void setObjectId(Long objectId) { this.objectId = objectId; }

    public Integer getWeight() { return weight; }
    public void setWeight(Integer weight) { this.weight = weight; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer isDeleted) { this.isDeleted = isDeleted; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
