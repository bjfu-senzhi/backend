-- M5 社区、审核、举报与通知演示数据
USE `senzhi_db`;
SET NAMES utf8mb4;

INSERT INTO `cms_post`
    (`id`, `author_id`, `category`, `title`, `content`, `status`,
     `published_title`, `published_content`, `published_at`, `review_note`, `created_at`)
VALUES
    (1, 9, 'OBSERVATION', '校园银杏观察记录', '记录教学楼北侧银杏在初冬的叶色变化、落果和鸟类取食情况。', 'PUBLISHED', '校园银杏观察记录', '记录教学楼北侧银杏在初冬的叶色变化、落果和鸟类取食情况。', NOW() - INTERVAL 8 DAY, NULL, NOW() - INTERVAL 9 DAY),
    (2, 9, 'SCIENCE', '如何通过叶序辨认常见树木', '叶序是植物识别的重要线索。本文结合校园常见树种介绍互生、对生和轮生叶序。', 'PUBLISHED', '如何通过叶序辨认常见树木', '叶序是植物识别的重要线索。本文结合校园常见树种介绍互生、对生和轮生叶序。', NOW() - INTERVAL 7 DAY, NULL, NOW() - INTERVAL 8 DAY),
    (3, 7, 'OBSERVATION', '银杏种子传播观察', '连续三天记录银杏种子从成熟、掉落到被动物搬运的过程。', 'PUBLISHED', '银杏种子传播观察', '连续三天记录银杏种子从成熟、掉落到被动物搬运的过程。', NOW() - INTERVAL 6 DAY, NULL, NOW() - INTERVAL 7 DAY),
    (4, 8, 'IDENTIFY', '请问这只水鸟是什么种类', '在湿地边观察到灰白色水鸟，喙较长，请结合体形和站姿帮助判断。', 'PUBLISHED', '请问这只水鸟是什么种类', '在湿地边观察到灰白色水鸟，喙较长，请结合体形和站姿帮助判断。', NOW() - INTERVAL 5 DAY, NULL, NOW() - INTERVAL 6 DAY),
    (5, 4, 'OBSERVATION', '林下苔藓样方记录', '在一平方米样方内记录苔藓覆盖度、湿度和主要伴生植物。', 'PUBLISHED', '林下苔藓样方记录', '在一平方米样方内记录苔藓覆盖度、湿度和主要伴生植物。', NOW() - INTERVAL 4 DAY, NULL, NOW() - INTERVAL 5 DAY),
    (6, 9, 'SCIENCE', '观鸟初学者需要准备的装备', '包括双筒望远镜、记录本、天气信息与保持安全距离的观察规范。', 'PUBLISHED', '观鸟初学者需要准备的装备', '包括双筒望远镜、记录本、天气信息与保持安全距离的观察规范。', NOW() - INTERVAL 3 DAY, NULL, NOW() - INTERVAL 4 DAY),
    (7, 9, 'SCIENCE', '冬季植物芽的辨识方法', '芽鳞、芽型和着生方式是冬季识别落叶树的重要依据。', 'PENDING', NULL, NULL, NULL, NULL, NOW() - INTERVAL 2 DAY),
    (8, 8, 'OBSERVATION', '湿地鸟类晨间活动记录', '清晨记录到多种鸟类活动，需要补充观察时间和距离说明。', 'RETURNED', NULL, NULL, NULL, '请补充观察时间、距离和天气条件。', NOW() - INTERVAL 2 DAY),
    (9, 9, 'IDENTIFY', '松树针叶束数求助', '这棵松树每束有两根针叶，是否可以作为识别依据？', 'DRAFT', NULL, NULL, NULL, NULL, NOW() - INTERVAL 1 DAY),
    (10, 4, 'SCIENCE', '未经核实的植物药材功效', '内容涉及未经核实的药用功效，现已下架并保留审核记录。', 'TAKEN_DOWN', '未经核实的植物药材功效', '内容涉及未经核实的药用功效，现已下架并保留审核记录。', NOW() - INTERVAL 10 DAY, '内容不具备可靠资料来源，已下架。', NOW() - INTERVAL 11 DAY)
ON DUPLICATE KEY UPDATE `title` = VALUES(`title`), `status` = VALUES(`status`);

INSERT INTO `cms_comment` (`id`, `post_id`, `user_id`, `content`, `status`, `created_at`)
VALUES
    (1, 1, 7, '建议补充记录当天的温度和风力，便于比较物候变化。', 'VISIBLE', NOW() - INTERVAL 7 DAY),
    (2, 1, 8, '鸟类取食记录很有价值，可以注明观察距离。', 'VISIBLE', NOW() - INTERVAL 6 DAY),
    (3, 2, 9, '互生和对生的示意图很清楚。', 'VISIBLE', NOW() - INTERVAL 5 DAY),
    (4, 4, 7, '从体形和水生环境看，可能属于鹭科，建议补充侧面照片。', 'VISIBLE', NOW() - INTERVAL 4 DAY)
ON DUPLICATE KEY UPDATE `content` = VALUES(`content`);

INSERT INTO `cms_post_like` (`id`, `post_id`, `user_id`, `is_deleted`)
VALUES
    (1, 1, 7, 0), (2, 1, 8, 0), (3, 1, 4, 0),
    (4, 2, 9, 0), (5, 2, 8, 0), (6, 4, 7, 0)
ON DUPLICATE KEY UPDATE `is_deleted` = VALUES(`is_deleted`);

INSERT INTO `cms_report`
    (`id`, `reporter_id`, `target_type`, `target_id`, `reason`, `status`, `handler_id`, `handle_note`, `handled_at`, `created_at`)
VALUES
    (1, 9, 'POST', 10, '内容疑似宣传未经证实的药用功效。', 'ACCEPTED', 2, '已下架并通知作者。', NOW() - INTERVAL 9 DAY, NOW() - INTERVAL 10 DAY),
    (2, 8, 'COMMENT', 1, '评论可能包含不准确的观察数据。', 'REJECTED', 2, '未发现违规，保留评论。', NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 4 DAY)
ON DUPLICATE KEY UPDATE `status` = VALUES(`status`);

INSERT INTO `cms_content_review`
    (`id`, `target_type`, `target_id`, `action`, `before_status`, `after_status`, `reason`, `operator_id`, `created_at`)
VALUES
    (1, 'POST', 10, 'TAKE_DOWN', 'PUBLISHED', 'TAKEN_DOWN', '内容不具备可靠资料来源，已下架。', 2, NOW() - INTERVAL 9 DAY),
    (2, 'REPORT', 1, 'REPORT_ACCEPT', 'PENDING', 'ACCEPTED', '举报成立，目标帖子已下架。', 2, NOW() - INTERVAL 9 DAY),
    (3, 'POST', 8, 'RETURN', 'PENDING', 'RETURNED', '请补充观察时间、距离和天气条件。', 2, NOW() - INTERVAL 1 DAY)
ON DUPLICATE KEY UPDATE `reason` = VALUES(`reason`);

INSERT INTO `sys_notification`
    (`id`, `recipient_id`, `type`, `title`, `content`, `biz_type`, `biz_id`, `link_url`, `is_read`, `read_at`, `created_at`)
VALUES
    (1, 4, 'CONTENT_REVIEW', '帖子审核未通过', '你的帖子“未经核实的植物药材功效”已被下架。', 'POST', 10, '#/community/10', 0, NULL, NOW() - INTERVAL 9 DAY),
    (2, 8, 'CONTENT_REVIEW', '帖子需要补充材料', '你的帖子“湿地鸟类晨间活动记录”已退回修改，请补充时间、距离和天气。', 'POST', 8, '#/community/mine', 0, NULL, NOW() - INTERVAL 1 DAY),
    (3, 9, 'CONTENT_REVIEW', '帖子审核通过', '你的帖子“校园银杏观察记录”已通过审核并公开发布。', 'POST', 1, '#/community/1', 1, NOW() - INTERVAL 7 DAY, NOW() - INTERVAL 8 DAY),
    (4, 9, 'SYSTEM', '欢迎使用森知平台', '你可以在个人中心管理分享、识别记录与站内通知。', 'USER', 9, '#/notifications', 0, NULL, NOW() - INTERVAL 12 DAY)
ON DUPLICATE KEY UPDATE `title` = VALUES(`title`), `content` = VALUES(`content`);
