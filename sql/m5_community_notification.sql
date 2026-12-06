-- ============================================================================
-- 森知野生动植物识别与知识服务平台 - M5 社区 / 审核 / 通知建表脚本
--
-- 归属模块：M5（feature-community-notify）
-- 独享写入表：cms_post、cms_comment、cms_post_like、cms_report、
--             cms_content_review、sys_notification
--
-- 使用方式（M1 尚未并入 01_schema.sql 前）：
--   mysql -u root -p123456 --default-character-set=utf8mb4 senzhi_db < sql/m5_community_notification.sql
-- ============================================================================

USE `senzhi_db`;
SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. cms_post：社区帖子
--    title/content/cover_file_id 保存作者正在编辑的工作版本；
--    published_* 保存当前已公开快照。已发布内容修改时只更新工作版本并进入待审核，
--    审核通过后才把工作版本复制为新的公开快照。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cms_post` (
    `id`                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '帖子主键',
    `author_id`               BIGINT UNSIGNED NOT NULL COMMENT '作者ID',
    `category`                VARCHAR(32)     NOT NULL COMMENT '分类：OBSERVATION观察笔记/SCIENCE科普分享/IDENTIFY求鉴定',
    `title`                   VARCHAR(200)    NOT NULL COMMENT '当前工作版本标题',
    `content`                 TEXT            NOT NULL COMMENT '当前工作版本正文',
    `cover_file_id`           BIGINT UNSIGNED NULL COMMENT '当前工作版本封面文件ID',
    `related_observation_id`  BIGINT UNSIGNED NULL COMMENT '关联观察记录ID（逻辑关联 M8）',
    `status`                  VARCHAR(20)     NOT NULL DEFAULT 'DRAFT' COMMENT '草稿/待审核/已发布/退回修改/已下架',
    `published_title`         VARCHAR(200)    NULL COMMENT '当前公开标题快照',
    `published_content`       TEXT            NULL COMMENT '当前公开正文快照',
    `published_cover_file_id` BIGINT UNSIGNED NULL COMMENT '当前公开封面文件ID快照',
    `published_at`            DATETIME        NULL COMMENT '首次公开时间',
    `review_note`             VARCHAR(500)    NULL COMMENT '最近一次审核意见',
    `is_deleted`              TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    `created_at`              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_cms_post_public` (`status`, `published_at`, `is_deleted`, `category`),
    KEY `idx_cms_post_author` (`author_id`, `status`, `is_deleted`),
    KEY `idx_cms_post_created` (`created_at`),
    CONSTRAINT `fk_cms_post_author` FOREIGN KEY (`author_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_cms_post_cover` FOREIGN KEY (`cover_file_id`) REFERENCES `sys_file` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_cms_post_published_cover` FOREIGN KEY (`published_cover_file_id`) REFERENCES `sys_file` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='社区帖子表';

-- ----------------------------------------------------------------------------
-- 2. cms_comment：帖子评论
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cms_comment` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `post_id`    BIGINT UNSIGNED NOT NULL,
    `user_id`    BIGINT UNSIGNED NOT NULL,
    `content`    VARCHAR(1000)   NOT NULL,
    `status`     VARCHAR(16)     NOT NULL DEFAULT 'VISIBLE' COMMENT 'VISIBLE可见/HIDDEN隐藏',
    `is_deleted` TINYINT(1)      NOT NULL DEFAULT 0,
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_cms_comment_post` (`post_id`, `status`, `is_deleted`, `created_at`),
    KEY `idx_cms_comment_user` (`user_id`, `is_deleted`),
    CONSTRAINT `fk_cms_comment_post` FOREIGN KEY (`post_id`) REFERENCES `cms_post` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_cms_comment_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='社区评论表';

-- ----------------------------------------------------------------------------
-- 3. cms_post_like：点赞记录
--    唯一键保证同一用户对同一帖子只有一条记录；取消点赞采用逻辑删除，
--    再次点赞时复用该行，避免产生重复有效记录。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cms_post_like` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `post_id`    BIGINT UNSIGNED NOT NULL,
    `user_id`    BIGINT UNSIGNED NOT NULL,
    `is_deleted` TINYINT(1)      NOT NULL DEFAULT 0,
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_cms_post_like_user` (`post_id`, `user_id`),
    KEY `idx_cms_post_like_user` (`user_id`, `is_deleted`),
    CONSTRAINT `fk_cms_post_like_post` FOREIGN KEY (`post_id`) REFERENCES `cms_post` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_cms_post_like_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='社区帖子点赞表';

-- ----------------------------------------------------------------------------
-- 4. cms_report：举报
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cms_report` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `reporter_id` BIGINT UNSIGNED NOT NULL,
    `target_type` VARCHAR(16)     NOT NULL COMMENT 'POST帖子/COMMENT评论',
    `target_id`   BIGINT UNSIGNED NOT NULL,
    `reason`      VARCHAR(500)    NOT NULL,
    `status`      VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待处理/ACCEPTED已受理/REJECTED已驳回',
    `handler_id`  BIGINT UNSIGNED NULL,
    `handle_note` VARCHAR(500)    NULL,
    `handled_at`  DATETIME        NULL,
    `is_deleted`  TINYINT(1)      NOT NULL DEFAULT 0,
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_cms_report_status` (`status`, `is_deleted`, `created_at`),
    KEY `idx_cms_report_target` (`target_type`, `target_id`),
    KEY `idx_cms_report_reporter` (`reporter_id`, `created_at`),
    CONSTRAINT `fk_cms_report_reporter` FOREIGN KEY (`reporter_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_cms_report_handler` FOREIGN KEY (`handler_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='社区举报表';

-- ----------------------------------------------------------------------------
-- 5. cms_content_review：内容状态流转与审核记录
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cms_content_review` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `target_type`   VARCHAR(16)     NOT NULL COMMENT 'POST帖子/COMMENT评论/REPORT举报',
    `target_id`     BIGINT UNSIGNED NOT NULL,
    `action`        VARCHAR(32)     NOT NULL COMMENT 'APPROVE/RETURN/TAKE_DOWN/REPORT_ACCEPT/REPORT_REJECT',
    `before_status` VARCHAR(20)     NULL,
    `after_status`  VARCHAR(20)     NULL,
    `reason`        VARCHAR(500)    NULL,
    `operator_id`   BIGINT UNSIGNED NOT NULL,
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_cms_review_target` (`target_type`, `target_id`, `created_at`),
    KEY `idx_cms_review_operator` (`operator_id`, `created_at`),
    CONSTRAINT `fk_cms_review_operator` FOREIGN KEY (`operator_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='社区内容审核记录表';

-- ----------------------------------------------------------------------------
-- 6. sys_notification：全站站内通知
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_notification` (
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `recipient_id` BIGINT UNSIGNED NOT NULL,
    `type`         VARCHAR(32)     NOT NULL COMMENT 'CONTENT_REVIEW/EXPERT_TASK/EXPERT_REPLY/FIELD_TASK等',
    `title`        VARCHAR(200)    NOT NULL,
    `content`      VARCHAR(1000)   NOT NULL,
    `biz_type`     VARCHAR(32)     NULL,
    `biz_id`       BIGINT UNSIGNED NULL,
    `link_url`     VARCHAR(500)    NULL,
    `is_read`      TINYINT(1)      NOT NULL DEFAULT 0,
    `read_at`      DATETIME        NULL,
    `is_deleted`   TINYINT(1)      NOT NULL DEFAULT 0,
    `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_notification_recipient` (`recipient_id`, `is_read`, `is_deleted`, `created_at`),
    KEY `idx_notification_biz` (`biz_type`, `biz_id`),
    CONSTRAINT `fk_notification_recipient` FOREIGN KEY (`recipient_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站内通知表';

-- M1 汇总 01_schema.sql 时，按上述外键依赖顺序并入本脚本。
