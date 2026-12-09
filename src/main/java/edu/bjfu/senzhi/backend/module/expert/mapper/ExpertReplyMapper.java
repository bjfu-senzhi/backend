package edu.bjfu.senzhi.backend.module.expert.mapper;

import edu.bjfu.senzhi.backend.module.expert.entity.ExpertReply;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface ExpertReplyMapper {
    int insert(@Param("row") ExpertReply row);

    List<ExpertReply> selectHistory(@Param("questionId") Long questionId);

    List<ExpertReply> selectSupplements(@Param("questionId") Long questionId);
}
