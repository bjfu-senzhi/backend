package edu.bjfu.senzhi.backend.module.community;

import edu.bjfu.senzhi.backend.module.community.enums.ContentTargetType;
import edu.bjfu.senzhi.backend.module.community.enums.PostCategory;
import edu.bjfu.senzhi.backend.module.community.enums.PostStatus;
import edu.bjfu.senzhi.backend.module.community.enums.ReportStatus;
import edu.bjfu.senzhi.backend.module.community.enums.ReviewAction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CommunityModelTest {

    @Test
    void postStatusesMatchTaskContract() {
        assertEquals("草稿", PostStatus.fromCode("DRAFT").getDisplayName());
        assertEquals("待审核", PostStatus.fromCode("PENDING").getDisplayName());
        assertEquals("已发布", PostStatus.fromCode("PUBLISHED").getDisplayName());
        assertEquals("退回修改", PostStatus.fromCode("RETURNED").getDisplayName());
        assertEquals("已下架", PostStatus.fromCode("TAKEN_DOWN").getDisplayName());
        assertNull(PostStatus.fromCode("UNKNOWN"));
    }

    @Test
    void categoriesAndTargetsAreClosedEnums() {
        assertEquals("观察笔记", PostCategory.fromCode("OBSERVATION").getDisplayName());
        assertEquals("科普分享", PostCategory.fromCode("SCIENCE").getDisplayName());
        assertEquals("求鉴定", PostCategory.fromCode("IDENTIFY").getDisplayName());
        assertEquals("帖子", ContentTargetType.fromCode("POST").getDisplayName());
        assertEquals("评论", ContentTargetType.fromCode("COMMENT").getDisplayName());
    }

    @Test
    void reviewAndReportActionsMatchApiCodes() {
        assertEquals("APPROVE", ReviewAction.fromCode("APPROVE").getCode());
        assertEquals("REPORT_ACCEPT", ReviewAction.fromCode("REPORT_ACCEPT").getCode());
        assertEquals("PENDING", ReportStatus.fromCode("PENDING").getCode());
        assertEquals("ACCEPTED", ReportStatus.fromCode("ACCEPTED").getCode());
        assertEquals("REJECTED", ReportStatus.fromCode("REJECTED").getCode());
    }
}
