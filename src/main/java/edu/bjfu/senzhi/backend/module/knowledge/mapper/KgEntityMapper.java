package edu.bjfu.senzhi.backend.module.knowledge.mapper;

import edu.bjfu.senzhi.backend.module.knowledge.entity.KgEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 知识实体 Mapper（表 kg_entity）。
 */
public interface KgEntityMapper {

    int insert(KgEntity entity);

    KgEntity selectById(@Param("id") Long id);

    List<KgEntity> selectByIds(@Param("ids") List<Long> ids);

    /** 按类型取全部有效实体，用于图谱与问答知识库。 */
    List<KgEntity> selectByType(@Param("entityType") String entityType);

    /** 物种实体：按 refId（bio_species.id）查询。 */
    KgEntity selectByRefId(@Param("entityType") String entityType, @Param("refId") Long refId);

    /** 问答知识条目：按主题取。 */
    List<KgEntity> selectKnowledgeByTopic(@Param("topic") String topic);

    int markDeleted(@Param("id") Long id);
}
