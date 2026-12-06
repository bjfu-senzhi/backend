package edu.bjfu.senzhi.backend.module.qa.mapper;

import edu.bjfu.senzhi.backend.module.qa.entity.QaAnswerReference;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 回答引用 Mapper（表 qa_answer_reference）。
 */
public interface QaAnswerReferenceMapper {

    int insert(QaAnswerReference reference);

    List<QaAnswerReference> selectByMessage(@Param("messageId") Long messageId);

    List<QaAnswerReference> selectByMessages(@Param("messageIds") List<Long> messageIds);
}
