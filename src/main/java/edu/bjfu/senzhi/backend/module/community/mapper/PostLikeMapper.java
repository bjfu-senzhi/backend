package edu.bjfu.senzhi.backend.module.community.mapper;

import edu.bjfu.senzhi.backend.module.community.entity.PostLike;
import org.apache.ibatis.annotations.Param;

public interface PostLikeMapper {
    PostLike selectAny(@Param("postId") Long postId, @Param("userId") Long userId);
    int insert(PostLike like);
    int reactivate(@Param("id") Long id);
    int deactivate(@Param("id") Long id);
    long countActive(@Param("postId") Long postId);
}
