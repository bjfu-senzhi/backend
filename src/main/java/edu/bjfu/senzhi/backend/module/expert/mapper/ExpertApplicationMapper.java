package edu.bjfu.senzhi.backend.module.expert.mapper;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.module.expert.entity.ExpertApplication;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertApplicationStatus;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface ExpertApplicationMapper {
    int insert(@Param("row") ExpertApplication row);

    ExpertApplication selectPending(@Param("expertId") Long expertId);

    List<ExpertApplication> selectHistory(@Param("expertId") Long expertId);

    ExpertApplication selectLatestApproved(@Param("expertId") Long expertId);

    List<ExpertApplication> selectReviewPage(@Param("q") PageQuery q);

    long countReviewPage(@Param("q") PageQuery q);

    /** Requires the profile lock and the caller's approval transaction. */
    int review(@Param("id") Long id,
               @Param("expertId") Long expertId,
               @Param("reviewerUserId") Long reviewerUserId,
               @Param("decision") ExpertApplicationStatus decision,
               @Param("note") String note);
    ExpertApplication selectById(@Param("id") Long id);
    java.util.List<ExpertApplication> selectAdminPage(@Param("q") edu.bjfu.senzhi.backend.module.expert.dto.ExpertReviewQuery query);
    long countAdminPage(@Param("q") edu.bjfu.senzhi.backend.module.expert.dto.ExpertReviewQuery query);
}
