package edu.bjfu.senzhi.backend.module.qa.mapper;

import edu.bjfu.senzhi.backend.module.qa.entity.QaChatMessage;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 问答消息 Mapper（表 qa_chat_message）。
 */
public interface QaChatMessageMapper {

    int insert(QaChatMessage message);

    QaChatMessage selectById(@Param("id") Long id);

    List<QaChatMessage> selectBySession(@Param("sessionId") Long sessionId);

    int markDeleted(@Param("sessionId") Long sessionId);
}
