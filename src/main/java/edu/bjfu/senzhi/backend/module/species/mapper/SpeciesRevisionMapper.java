package edu.bjfu.senzhi.backend.module.species.mapper;

import edu.bjfu.senzhi.backend.module.species.entity.SpeciesRevision;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 物种资料修订 Mapper（M2 独享写入 bio_species_revision）。
 */
public interface SpeciesRevisionMapper {

    int insert(SpeciesRevision revision);

    SpeciesRevision selectById(@Param("id") Long id);

    List<SpeciesRevision> selectBySpeciesId(@Param("speciesId") Long speciesId);

    List<SpeciesRevision> selectPage(@Param("status") String status,
                                     @Param("offset") int offset,
                                     @Param("limit") int limit);

    long countPage(@Param("status") String status);

    int updateReview(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("reviewerId") Long reviewerId,
                     @Param("comment") String comment);
}
