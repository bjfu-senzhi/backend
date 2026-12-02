-- ============================================================================
-- 森知野生动植物识别与知识服务平台 — 核心建表脚本（DDL）
-- 适用环境：MySQL 8.0+ | 引擎：InnoDB | 字符集：utf8mb4
--
-- 全组公共建表约定：
--   1. 主键统一使用 BIGINT UNSIGNED AUTO_INCREMENT。
--   2. 时间字段统一使用 created_at / updated_at DATETIME。
--   3. 逻辑删除统一使用 is_deleted TINYINT(1) DEFAULT 0（0正常，1已删）。
--   4. 涉及历史关联的外键严禁使用 ON DELETE CASCADE，统一使用 ON DELETE RESTRICT。
--   5. WGS84 地理坐标统一使用 DECIMAL(9,6)（经度 -180~180，纬度 -90~90）。
--
-- 当前已包含：M1 基座、账号权限与公共文件模块（5 张表）
--   1. sys_user
--   2. sys_role
--   3. sys_user_role
--   4. sys_file
--   5. sys_file_relation
-- ============================================================================

USE `senzhi_db`;
SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. sys_user：系统用户表（M1 独享写入）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_user` (
    `id`                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户主键ID',
    `username`             VARCHAR(64)     NOT NULL COMMENT '登录账号（全系统唯一）',
    `password_hash`        VARCHAR(255)    NOT NULL COMMENT 'PBKDF2-SHA256 加盐密码摘要，严禁明文存储',
    `real_name`            VARCHAR(64)     NOT NULL COMMENT '用户姓名/显示名称',
    `email`                VARCHAR(128)    NULL     COMMENT '联系邮箱（可空，非空时唯一，可用于找回密码）',
    `phone`                VARCHAR(32)     NULL     COMMENT '联系电话',
    `avatar_file_id`       BIGINT UNSIGNED NULL     COMMENT '头像文件ID（逻辑关联 sys_file.id）',
    `security_question`    VARCHAR(128)    NULL     COMMENT '密保问题（用于重置密码）',
    `security_answer_hash` VARCHAR(255)    NULL     COMMENT '密保答案摘要（PBKDF2-SHA256）',
    `status`               TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '账号状态：1正常，0禁用',
    `is_deleted`           TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0正常，1已删除',
    `last_login_at`        DATETIME        NULL     COMMENT '最近登录时间',
    `created_at`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册/创建时间',
    `updated_at`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_user_username` (`username`),
    UNIQUE KEY `uk_sys_user_email` (`email`),
    KEY `idx_sys_user_status_deleted` (`status`, `is_deleted`),
    KEY `idx_sys_user_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户表';

-- ----------------------------------------------------------------------------
-- 2. sys_role：系统角色表（M1 独享写入）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_role` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色主键ID',
    `role_code`      VARCHAR(32)     NOT NULL COMMENT '角色编码：SUPER_ADMIN/SYS_ADMIN/ORG_ADMIN/FIELD_WORKER/EXPERT/USER',
    `role_name`      VARCHAR(64)     NOT NULL COMMENT '角色中文名称',
    `is_super_admin` TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否超级管理员角色：1是，0否',
    `data_scope`     VARCHAR(32)     NOT NULL DEFAULT 'SELF' COMMENT '默认数据范围：ALL/PLATFORM/ORG/ASSIGNED/SELF',
    `description`    VARCHAR(255)    NULL     COMMENT '角色职责说明',
    `status`         TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '角色状态：1启用，0停用',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统角色表';

-- ----------------------------------------------------------------------------
-- 3. sys_user_role：用户角色关联表（M1 独享写入）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_user_role` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联主键ID',
    `user_id`    BIGINT UNSIGNED NOT NULL COMMENT '用户ID（关联 sys_user.id）',
    `role_id`    BIGINT UNSIGNED NOT NULL COMMENT '角色ID（关联 sys_role.id）',
    `granted_by` BIGINT UNSIGNED NULL     COMMENT '授权操作人用户ID（实际登录账号）',
    `granted_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
    `remark`     VARCHAR(255)    NULL     COMMENT '授权/变更备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_user_role` (`user_id`, `role_id`),
    KEY `idx_sys_user_role_role_id` (`role_id`),
    KEY `idx_sys_user_role_granted_by` (`granted_by`),
    CONSTRAINT `fk_sys_user_role_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_sys_user_role_role` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户与角色关联表';

-- ----------------------------------------------------------------------------
-- 4. sys_file：公共文件记录表（M1 独享写入）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_file` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '文件主键ID',
    `original_name`  VARCHAR(255)    NOT NULL COMMENT '上传原始文件名',
    `stored_name`    VARCHAR(128)    NOT NULL COMMENT '服务端安全重命名文件名（全局唯一）',
    `storage_path`   VARCHAR(512)    NOT NULL COMMENT '服务端相对存储路径',
    `file_ext`       VARCHAR(32)     NOT NULL COMMENT '小写文件扩展名（如 jpg/png/wav/mp3/pdf）',
    `mime_type`      VARCHAR(128)    NOT NULL COMMENT 'MIME 类型',
    `media_category` VARCHAR(32)     NOT NULL DEFAULT 'OTHER' COMMENT '介质分类：IMAGE/AUDIO/DOC/OTHER',
    `file_size`      BIGINT UNSIGNED NOT NULL COMMENT '文件大小（字节）',
    `sha256_hash`    CHAR(64)        NULL     COMMENT '文件内容 SHA-256 校验值',
    `access_scope`   VARCHAR(32)     NOT NULL DEFAULT 'PRIVATE' COMMENT '访问控制级别：PUBLIC公开/ORG单位内/PRIVATE仅本人及授权管理',
    `org_id`         BIGINT UNSIGNED NULL     COMMENT '所属单位ID（用于单位间数据隔离，可空）',
    `uploader_id`    BIGINT UNSIGNED NOT NULL COMMENT '上传用户ID（关联 sys_user.id）',
    `is_deleted`     TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0正常，1已删除',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    `updated_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_file_stored_name` (`stored_name`),
    KEY `idx_sys_file_uploader_deleted` (`uploader_id`, `is_deleted`),
    KEY `idx_sys_file_category_scope` (`media_category`, `access_scope`, `is_deleted`),
    KEY `idx_sys_file_org_deleted` (`org_id`, `is_deleted`),
    CONSTRAINT `fk_sys_file_uploader` FOREIGN KEY (`uploader_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公共文件记录表';

-- ----------------------------------------------------------------------------
-- 5. sys_file_relation：文件业务关联表（M1 独享写入）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_file_relation` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联主键ID',
    `biz_type`   VARCHAR(64)     NOT NULL COMMENT '业务对象类型：USER_AVATAR/SPECIES/IDENTIFY/OBSERVATION/POST/EXPERT_CERT/EXPERT_Q等',
    `biz_id`     BIGINT UNSIGNED NOT NULL COMMENT '业务对象主键ID',
    `file_id`    BIGINT UNSIGNED NOT NULL COMMENT '文件ID（关联 sys_file.id）',
    `sort_order` INT             NOT NULL DEFAULT 0 COMMENT '展示排序号（升序）',
    `created_by` BIGINT UNSIGNED NOT NULL COMMENT '创建关联的用户ID',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_file_rel_biz_file` (`biz_type`, `biz_id`, `file_id`),
    KEY `idx_sys_file_rel_file_id` (`file_id`),
    KEY `idx_sys_file_rel_biz` (`biz_type`, `biz_id`),
    CONSTRAINT `fk_sys_file_relation_file` FOREIGN KEY (`file_id`) REFERENCES `sys_file` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件与业务对象关联表';

-- ============================================================================
-- 后续 M2–M9 模块建表 DDL 将在各模块评审定稿后按外键依赖顺序接入本文件。
-- ============================================================================
