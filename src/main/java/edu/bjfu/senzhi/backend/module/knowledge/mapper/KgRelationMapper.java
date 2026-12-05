package edu.bjfu.senzhi.backend.module.knowledge.mapper;

import edu.bjfu.senzhi.backend.module.knowledge.entity.KgRelation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 知识关系 Mapper（表 kg_relation）。
 */
public interface KgRelationMapper {

    int insert(KgRelation relation);

    KgRelation selectById(@Param("id") Long id);

    /** 以某实体为中心的一跳关系（主体或客体命中）。 */
    List<KgRelation> selectNeighbors(@Param("entityId") Long entityId);

    /** 全部有效关系，用于全局图谱。 */
    List<KgRelation> selectAllValid();

    /** 统计某实体的连线数，用于节点大小。 */
    int countByEntity(@Param("entityId") Long entityId);

    /** 受控逻辑删除（需先校验归属）。 */
    int markDeleted(@Param("id") Long id);
}
