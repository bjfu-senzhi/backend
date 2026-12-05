package edu.bjfu.senzhi.backend.module.species.mapper;

import edu.bjfu.senzhi.backend.module.species.dto.SpeciesQuery;
import edu.bjfu.senzhi.backend.module.species.entity.Species;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 物种档案 Mapper（M2 独享写入 bio_species）。
 */
public interface SpeciesMapper {

    List<Species> selectPage(@Param("q") SpeciesQuery query);

    long countPage(@Param("q") SpeciesQuery query);

    /** 一对一：物种 + 所属属节点 */
    Species selectById(@Param("id") Long id);

    List<Species> selectAllBrief();

    List<Species> selectBriefByIds(@Param("ids") Collection<Long> ids);

    int insert(Species species);

    int updateSelective(Species species);

    int logicDelete(@Param("id") Long id);

    int batchLogicDelete(@Param("ids") List<Long> ids);

    int increaseViewCount(@Param("id") Long id);
}
