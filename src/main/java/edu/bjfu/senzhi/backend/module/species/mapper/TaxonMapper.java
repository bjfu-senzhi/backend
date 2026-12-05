package edu.bjfu.senzhi.backend.module.species.mapper;

import edu.bjfu.senzhi.backend.module.species.entity.Taxon;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 分类树 Mapper（M2 独享写入 bio_taxon）。
 */
public interface TaxonMapper {

    List<Taxon> selectAll();

    Taxon selectById(@Param("id") Long id);

    List<Taxon> selectChildren(@Param("parentId") Long parentId);

    /** 一对多：节点 + 直接下级 */
    Taxon selectByIdWithChildren(@Param("id") Long id);
}
