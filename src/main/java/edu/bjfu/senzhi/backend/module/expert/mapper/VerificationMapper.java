package edu.bjfu.senzhi.backend.module.expert.mapper;

import edu.bjfu.senzhi.backend.module.expert.entity.Verification;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface VerificationMapper {
    int insert(@Param("row") Verification row);

    List<Verification> selectHistory(@Param("requestId") Long requestId);

    Verification selectLatest(@Param("requestId") Long requestId);

    /** Write before the guarded parent transition in the same transaction. */
    int recordSupplement(@Param("id") Long id,
                         @Param("requestId") Long requestId,
                         @Param("requesterUserId") Long requesterUserId,
                         @Param("expectedVersion") Long expectedVersion,
                         @Param("body") String body);
}
