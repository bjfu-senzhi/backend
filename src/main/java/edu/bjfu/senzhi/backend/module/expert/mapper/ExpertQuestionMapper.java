package edu.bjfu.senzhi.backend.module.expert.mapper;

import edu.bjfu.senzhi.backend.module.expert.dto.ExpertQuestionQuery;
import edu.bjfu.senzhi.backend.module.expert.dto.ExpertWorkbenchRow;
import edu.bjfu.senzhi.backend.module.expert.dto.PublicExpertQuestionRow;
import edu.bjfu.senzhi.backend.module.expert.entity.ExpertQuestion;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertQuestionStatus;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertQuestionVisibility;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface ExpertQuestionMapper {
    int insert(@Param("row") ExpertQuestion row);

    ExpertQuestion selectById(@Param("id") Long id);

    /** Lock the current question within the caller's transaction. */
    ExpertQuestion selectByIdForUpdate(@Param("id") Long id);

    List<ExpertQuestion> selectOwnerPage(@Param("requesterUserId") Long requesterUserId,
                                         @Param("q") ExpertQuestionQuery q);

    long countOwnerPage(@Param("requesterUserId") Long requesterUserId, @Param("q") ExpertQuestionQuery q);

    List<ExpertQuestion> selectUnassignedPage(@Param("q") ExpertQuestionQuery q);

    long countUnassignedPage(@Param("q") ExpertQuestionQuery q);

    List<ExpertWorkbenchRow> selectWorkbenchPage(@Param("expertId") Long expertId,
                                                 @Param("q") ExpertQuestionQuery q);

    long countWorkbenchPage(@Param("expertId") Long expertId, @Param("q") ExpertQuestionQuery q);

    List<PublicExpertQuestionRow> selectPublicPage(@Param("q") ExpertQuestionQuery q);

    long countPublicPage(@Param("q") ExpertQuestionQuery q);

    /** The caller checks the allowed transition and commits related records atomically. */
    int updateStatus(@Param("id") Long id,
                     @Param("expectedStatus") ExpertQuestionStatus expectedStatus,
                     @Param("nextStatus") ExpertQuestionStatus nextStatus,
                     @Param("expectedVersion") Long expectedVersion);

    int updateVisibility(@Param("id") Long id,
                         @Param("requesterUserId") Long requesterUserId,
                         @Param("expectedStatus") ExpertQuestionStatus expectedStatus,
                         @Param("visibility") ExpertQuestionVisibility visibility,
                         @Param("expectedVersion") Long expectedVersion);

    int close(@Param("id") Long id,
              @Param("requesterUserId") Long requesterUserId,
              @Param("expectedVersion") Long expectedVersion);

    int archive(@Param("id") Long id,
                @Param("actorUserId") Long actorUserId,
                @Param("expectedVersion") Long expectedVersion);
    Long selectTransferredId(@Param("userId") Long userId, @Param("messageId") Long messageId);
    List<ExpertQuestion> selectAdminPage(@Param("q") ExpertQuestionQuery query);
    long countAdminPage(@Param("q") ExpertQuestionQuery query);
    List<ExpertQuestion> selectHistoryPage(@Param("expertId") Long expertId, @Param("q") ExpertQuestionQuery query);
    long countHistoryPage(@Param("expertId") Long expertId, @Param("q") ExpertQuestionQuery query);
    List<PublicExpertQuestionRow> selectPublishedPage(@Param("q") ExpertQuestionQuery query);
    long countPublishedPage(@Param("q") ExpertQuestionQuery query);
    PublicExpertQuestionRow selectPublished(@Param("id") Long id);
    int publish(@Param("id") Long id, @Param("owner") Long owner, @Param("version") Long version,
                @Param("visibility") ExpertQuestionVisibility visibility, @Param("title") String title,
                @Param("question") String question, @Param("answer") String answer);
    int touch(@Param("id") Long id, @Param("status") ExpertQuestionStatus status, @Param("version") Long version);
}
