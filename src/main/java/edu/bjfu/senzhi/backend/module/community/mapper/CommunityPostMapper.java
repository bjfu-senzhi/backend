package edu.bjfu.senzhi.backend.module.community.mapper;

import edu.bjfu.senzhi.backend.module.community.dto.PostQuery;
import edu.bjfu.senzhi.backend.module.community.entity.CommunityPost;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CommunityPostMapper {
    int insert(CommunityPost post);
    CommunityPost selectById(@Param("id") Long id);
    CommunityPost selectByIdForUpdate(@Param("id") Long id);
    CommunityPost selectPublicById(@Param("id") Long id, @Param("currentUserId") Long currentUserId);
    List<CommunityPost> selectPublicPage(@Param("q") PostQuery query, @Param("currentUserId") Long currentUserId);
    long countPublicPage(@Param("q") PostQuery query);
    List<CommunityPost> selectMinePage(@Param("q") PostQuery query, @Param("userId") Long userId);
    long countMinePage(@Param("q") PostQuery query, @Param("userId") Long userId);
    List<CommunityPost> selectAdminPage(@Param("q") PostQuery query);
    long countAdminPage(@Param("q") PostQuery query);
    int updateWork(@Param("p") CommunityPost post, @Param("userId") Long userId);
    int submit(@Param("id") Long id, @Param("userId") Long userId);
    int publish(@Param("id") Long id);
    int updateStatus(@Param("id") Long id, @Param("status") String status, @Param("reviewNote") String reviewNote);
    int markDeleted(@Param("id") Long id, @Param("userId") Long userId, @Param("admin") boolean admin);
}
