package edu.bjfu.senzhi.backend.module.overview.mapper;

import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

/** 首页只读查询，不直接使用其他成员的 Mapper。 */
public interface PublicHomeMapper {
    Map<String, Object> selectStats();
    List<Map<String, Object>> selectRecommendedSpecies(@Param("limit") int limit);
    List<Map<String, Object>> selectPublicPosts(@Param("science") boolean science,
                                               @Param("limit") int limit);
}
