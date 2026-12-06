package edu.bjfu.senzhi.backend.module.community.mapper;

import edu.bjfu.senzhi.backend.module.community.dto.ReviewQuery;
import edu.bjfu.senzhi.backend.module.community.entity.ContentReview;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ContentReviewMapper {
    int insert(ContentReview review);
    List<ContentReview> selectPage(@Param("q") ReviewQuery query);
    long countPage(@Param("q") ReviewQuery query);
}
