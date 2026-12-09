package edu.bjfu.senzhi.backend.module.sample.mapper;

import edu.bjfu.senzhi.backend.module.sample.dto.SampleQuery;
import edu.bjfu.senzhi.backend.module.sample.entity.SpeciesSample;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 物种样本 Mapper（表 bio_species_sample）。
 */
public interface SpeciesSampleMapper {

    int insert(SpeciesSample sample);

    SpeciesSample selectById(@Param("id") Long id);

    /** 按文件查样本：用于“一份媒体只对应一条样本”的幂等判断。 */
    SpeciesSample selectByFileId(@Param("fileId") Long fileId);

    List<SpeciesSample> selectPage(@Param("q") SampleQuery q,
                                   @Param("userId") Long userId,
                                   @Param("admin") boolean admin);

    long countPage(@Param("q") SampleQuery q,
                   @Param("userId") Long userId,
                   @Param("admin") boolean admin);

    int markDeleted(@Param("id") Long id);

    /** 仅在样本仍待鉴定（species_id 为空）时补全物种，返回受影响行数。 */
    int updateSpeciesIfPending(@Param("id") Long id, @Param("speciesId") Long speciesId);

    long countAll(@Param("userId") Long userId,
                  @Param("admin") boolean admin);

    long countPending(@Param("userId") Long userId,
                      @Param("admin") boolean admin);

    long countByType(@Param("sampleType") String sampleType,
                     @Param("userId") Long userId,
                     @Param("admin") boolean admin);

    /**
     * 按物种 + 介质聚合，返回列：speciesId / sampleType / cnt。
     * 待鉴定样本的 speciesId 为 null。
     */
    List<Map<String, Object>> countGroupBySpeciesAndType(@Param("userId") Long userId,
                                                         @Param("admin") boolean admin);
}
