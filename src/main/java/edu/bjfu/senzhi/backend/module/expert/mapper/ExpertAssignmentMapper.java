package edu.bjfu.senzhi.backend.module.expert.mapper;

import edu.bjfu.senzhi.backend.module.expert.entity.ExpertAssignment;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface ExpertAssignmentMapper {
    int insert(@Param("row") ExpertAssignment row);

    ExpertAssignment selectActive(@Param("questionId") Long questionId);

    List<ExpertAssignment> selectHistory(@Param("questionId") Long questionId);

    int accept(@Param("id") Long id, @Param("expertId") Long expertId);

    int decline(@Param("id") Long id, @Param("expertId") Long expertId, @Param("reason") String reason);

    int complete(@Param("id") Long id, @Param("questionId") Long questionId);
}
