package edu.bjfu.senzhi.backend.module.knowledge.entity;

import java.time.LocalDateTime;

/**
 * 知识实体（图谱节点 / 问答知识条目），对应表 kg_entity（M3 独享写入）。
 *
 * <p>entityType 取值：SPECIES、HABITAT、FOOD、CATEGORY、OBSERVATION、KNOWLEDGE。
 * 物种类实体的 refId 指向 bio_species.id，跨界校验由 M2 的 SpeciesReadService 提供。</p>
 */
public class KgEntity {

    private Long id;
    /** 实体类型，见类注释。 */
    private String entityType;
    /** 外部实体ID，物种指向 bio_species.id。 */
    private Long refId;
    /** 显示名称。 */
    private String name;
    /** 摘要；KNOWLEDGE 类型存放答案正文。 */
    private String summary;
    /** 关键词，逗号分隔，仅 KNOWLEDGE 使用。 */
    private String keywords;
    /** 问答主题：SPECIES/IMAGE/OBSERVE/PLATFORM。 */
    private String topic;
    /** 资料来源，用于溯源。 */
    private String source;
    private Integer status;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public Long getRefId() { return refId; }
    public void setRefId(Long refId) { this.refId = refId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getKeywords() { return keywords; }
    public void setKeywords(String keywords) { this.keywords = keywords; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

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
