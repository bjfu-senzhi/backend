-- ============================================================================
-- 森知野生动植物识别与知识服务平台 — M2 生物分类树 / 物种图鉴 建表脚本（草案）
--
-- 归属模块：M2（feature-species）
-- 独享写入表：bio_taxon、bio_species、bio_species_favorite、bio_species_revision
--
-- 使用方式（M1 尚未并入 01_schema.sql 前，本地联调可直接执行）：
--   mysql -u root -p123456 --default-character-set=utf8mb4 senzhi_db < sql/m2_species_taxonomy.sql
--
-- 说明：
--   1. 本文件为 M2 建表草案，评审通过后由 M1 按外键依赖顺序并入 sql/01_schema.sql，
--      本文件届时删除，避免同一张表出现两处 DDL。
--   2. bio_species 同时被 M4（样本 species_id）等模块引用，建表后 M4 可补外键。
--   3. 全组约定：BIGINT UNSIGNED 主键、created_at / updated_at、is_deleted 逻辑删除、
--      历史关联数据一律 ON DELETE RESTRICT，禁止级联物理删除。
-- ============================================================================

USE `senzhi_db`;
SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. bio_taxon：生物分类节点（界门纲目科属，1-6 级；第 7 级「种」在 bio_species）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bio_taxon` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '分类节点ID',
    `parent_id`   BIGINT UNSIGNED NULL     COMMENT '父节点ID，顶级为 NULL',
    `name`        VARCHAR(100)    NOT NULL COMMENT '中文名',
    `latin_name`  VARCHAR(150)    NULL     COMMENT '拉丁名',
    `taxon_rank`  VARCHAR(16)     NOT NULL COMMENT '层级：KINGDOM/PHYLUM/CLASS/ORDER/FAMILY/GENUS',
    `tree_level`  TINYINT         NOT NULL COMMENT '树层级 1-6',
    `sort_no`     INT             NOT NULL DEFAULT 0 COMMENT '同级排序号',
    `description` VARCHAR(500)    NULL     COMMENT '节点说明',
    `is_deleted`  TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_bio_taxon_parent` (`parent_id`),
    KEY `idx_bio_taxon_level` (`tree_level`),
    KEY `idx_bio_taxon_name` (`name`),
    CONSTRAINT `fk_bio_taxon_parent` FOREIGN KEY (`parent_id`)
        REFERENCES `bio_taxon` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='生物分类节点（界门纲目科属）';

-- ----------------------------------------------------------------------------
-- 2. bio_species：物种档案（分类树第 7 级「种」）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bio_species` (
    `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '物种ID',
    `taxon_id`        BIGINT UNSIGNED NOT NULL COMMENT '所属「属」节点 bio_taxon.id',
    `cn_name`         VARCHAR(100)    NOT NULL COMMENT '中文名',
    `scientific_name` VARCHAR(150)    NOT NULL COMMENT '学名',
    `alias`           VARCHAR(100)    NULL     COMMENT '别名',
    `habitat`         VARCHAR(255)    NULL     COMMENT '生境',
    `morphology`      TEXT            NULL     COMMENT '形态特征',
    `intro`           TEXT            NULL     COMMENT '简介',
    `source`          VARCHAR(255)    NULL     COMMENT '资料来源',
    `image_file_id`   BIGINT UNSIGNED NULL     COMMENT '图片文件ID（sys_file.id，逻辑关联）',
    `protected_level` VARCHAR(32)     NULL     COMMENT '保护级别：国家一级/国家二级/省级/无',
    `status`          TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '状态：0草稿，1已发布',
    `view_count`      INT             NOT NULL DEFAULT 0 COMMENT '浏览量',
    `created_by`      BIGINT UNSIGNED NULL     COMMENT '创建人 sys_user.id',
    `is_deleted`      TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删',
    `created_at`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_bio_species_taxon` (`taxon_id`),
    KEY `idx_bio_species_name` (`cn_name`),
    KEY `idx_bio_species_status_deleted` (`status`, `is_deleted`),
    CONSTRAINT `fk_bio_species_taxon` FOREIGN KEY (`taxon_id`)
        REFERENCES `bio_taxon` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_bio_species_creator` FOREIGN KEY (`created_by`)
        REFERENCES `sys_user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物种档案';

-- ----------------------------------------------------------------------------
-- 3. bio_species_favorite：物种收藏（用户 + 物种唯一）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bio_species_favorite` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT UNSIGNED NOT NULL COMMENT '收藏用户 sys_user.id',
    `species_id` BIGINT UNSIGNED NOT NULL COMMENT '物种 bio_species.id',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_bio_favorite_user_species` (`user_id`, `species_id`),
    KEY `idx_bio_favorite_species` (`species_id`),
    CONSTRAINT `fk_bio_favorite_user` FOREIGN KEY (`user_id`)
        REFERENCES `sys_user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_bio_favorite_species` FOREIGN KEY (`species_id`)
        REFERENCES `bio_species` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物种收藏';

-- ----------------------------------------------------------------------------
-- 4. bio_species_revision：物种资料修订（提交 → 审核 → 回写/留痕）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bio_species_revision` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `species_id`     BIGINT UNSIGNED NOT NULL COMMENT '物种 bio_species.id',
    `applicant_id`   BIGINT UNSIGNED NOT NULL COMMENT '提交人 sys_user.id',
    `reason`         VARCHAR(255)    NOT NULL COMMENT '修订理由',
    `changes_json`   JSON            NOT NULL COMMENT '拟修改字段（camelCase 键）',
    `status`         VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
    `reviewer_id`    BIGINT UNSIGNED NULL     COMMENT '审核人 sys_user.id',
    `review_comment` VARCHAR(255)    NULL     COMMENT '审核意见',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `reviewed_at`    DATETIME        NULL     COMMENT '审核时间',
    PRIMARY KEY (`id`),
    KEY `idx_bio_revision_species` (`species_id`),
    KEY `idx_bio_revision_status` (`status`),
    CONSTRAINT `fk_bio_revision_species` FOREIGN KEY (`species_id`)
        REFERENCES `bio_species` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_bio_revision_applicant` FOREIGN KEY (`applicant_id`)
        REFERENCES `sys_user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_bio_revision_reviewer` FOREIGN KEY (`reviewer_id`)
        REFERENCES `sys_user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物种资料修订审核';
