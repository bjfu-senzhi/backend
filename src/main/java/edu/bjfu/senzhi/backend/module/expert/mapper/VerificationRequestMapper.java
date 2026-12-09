package edu.bjfu.senzhi.backend.module.expert.mapper;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.module.expert.entity.VerificationRequest;
import edu.bjfu.senzhi.backend.module.expert.enums.VerificationRequestStatus;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface VerificationRequestMapper {
    int insert(@Param("row") VerificationRequest row);

    VerificationRequest selectById(@Param("id") Long id);

    /** Lock the current aggregate within the caller's transaction. */
    VerificationRequest selectByIdForUpdate(@Param("id") Long id);

    List<VerificationRequest> selectByIdentifyResult(@Param("identifyResultId") Long identifyResultId);

    List<VerificationRequest> selectByObservation(@Param("observationId") Long observationId);

    List<VerificationRequest> selectOwnerPage(@Param("requesterUserId") Long requesterUserId,
                                              @Param("q") PageQuery q);

    long countOwnerPage(@Param("requesterUserId") Long requesterUserId, @Param("q") PageQuery q);

    List<VerificationRequest> selectExpertPendingPage(@Param("expertId") Long expertId, @Param("q") PageQuery q);

    long countExpertPendingPage(@Param("expertId") Long expertId, @Param("q") PageQuery q);

    int assign(@Param("id") Long id,
               @Param("expertId") Long expertId,
               @Param("expectedVersion") Long expectedVersion);

    int updateStatus(@Param("id") Long id,
                     @Param("expectedStatus") VerificationRequestStatus expectedStatus,
                     @Param("nextStatus") VerificationRequestStatus nextStatus,
                     @Param("expectedVersion") Long expectedVersion);

    int archive(@Param("id") Long id,
                @Param("actorUserId") Long actorUserId,
                @Param("expectedVersion") Long expectedVersion);
    int insertWithSource(@Param("row") VerificationRequest row);
    java.util.List<VerificationRequest> selectScopedPage(@Param("q") edu.bjfu.senzhi.backend.module.expert.dto.ExpertReviewQuery query,
            @Param("owner") Long owner, @Param("expert") Long expert);
    long countScopedPage(@Param("q") edu.bjfu.senzhi.backend.module.expert.dto.ExpertReviewQuery query,
            @Param("owner") Long owner, @Param("expert") Long expert);
    VerificationRequest selectProvenance(@Param("id") Long id);
}
