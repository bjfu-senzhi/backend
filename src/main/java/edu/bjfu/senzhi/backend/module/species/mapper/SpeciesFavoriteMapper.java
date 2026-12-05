package edu.bjfu.senzhi.backend.module.species.mapper;

import edu.bjfu.senzhi.backend.module.species.entity.Species;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 物种收藏 Mapper（M2 独享写入 bio_species_favorite）。
 */
public interface SpeciesFavoriteMapper {

    int insertIgnore(@Param("userId") Long userId, @Param("speciesId") Long speciesId);

    int delete(@Param("userId") Long userId, @Param("speciesId") Long speciesId);

    int exists(@Param("userId") Long userId, @Param("speciesId") Long speciesId);

    int countBySpecies(@Param("speciesId") Long speciesId);

    /** 多对多：用户 → 收藏的物种 */
    List<Species> selectByUser(@Param("userId") Long userId);
}
