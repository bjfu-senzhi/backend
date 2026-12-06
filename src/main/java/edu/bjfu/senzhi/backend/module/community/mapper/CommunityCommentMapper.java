package edu.bjfu.senzhi.backend.module.community.mapper;

import edu.bjfu.senzhi.backend.module.community.entity.CommunityComment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CommunityCommentMapper {
    int insert(CommunityComment comment);
    CommunityComment selectById(@Param("id") Long id);
    List<CommunityComment> selectByPost(@Param("postId") Long postId);
    int markDeleted(@Param("id") Long id, @Param("userId") Long userId, @Param("admin") boolean admin);
    int markHidden(@Param("id") Long id);
}
