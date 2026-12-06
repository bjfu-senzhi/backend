package edu.bjfu.senzhi.backend.module.qa.mapper;

import edu.bjfu.senzhi.backend.module.qa.entity.QaChatSession;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 问答会话 Mapper（表 qa_chat_session）。
 */
public interface QaChatSessionMapper {

    int insert(QaChatSession session);

    QaChatSession selectById(@Param("id") Long id);

    List<QaChatSession> selectByUser(@Param("userId") Long userId);

    int touch(@Param("id") Long id);

    int markDeleted(@Param("id") Long id, @Param("userId") Long userId);
}
