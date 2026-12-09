package edu.bjfu.senzhi.backend.module.expert.mapper;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.module.expert.entity.ExpertProfile;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface ExpertProfileMapper {
    int insert(@Param("row") ExpertProfile row);

    ExpertProfile selectById(@Param("id") Long id);

    /** Lock the current aggregate within the caller's transaction. */
    ExpertProfile selectByIdForUpdate(@Param("id") Long id);

    ExpertProfile selectByUserId(@Param("userId") Long userId);

    List<ExpertProfile> selectActivePage(@Param("q") PageQuery q);

    long countActivePage(@Param("q") PageQuery q);

    /** Requires the profile lock and coordination with the M1 role owner. */
    int archive(@Param("id") Long id, @Param("actorUserId") Long actorUserId);
    java.util.List<ExpertProfile> selectCertifiedProfiles();
}
