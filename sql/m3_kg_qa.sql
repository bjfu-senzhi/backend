-- =============================================================================
-- M3 知识关系图谱 + 知道问答：建表脚本
-- 归属：M3（feature-kg-qa）
-- 独享写入：kg_entity、kg_relation、qa_chat_session、qa_chat_message、qa_answer_reference
-- 说明：本模块不新建物种表，物种信息通过 kg_entity.ref_id 关联 bio_species（经
--       SpeciesReadService 校验），符合"禁止跨模块注入 Mapper"的协作约定。
-- 数据库：MySQL 8.0，密码统一 123456
-- =============================================================================

USE senzhi;

-- -----------------------------------------------------------------------------
-- 1. 知识实体（图谱节点 + 问答知识条目）
--    entity_type：
--      SPECIES      物种（ref_id 指向 bio_species.id）
--      HABITAT      生境
--      FOOD         食物
--      CATEGORY     分类单元
--      OBSERVATION  观察点位
--      KNOWLEDGE    问答知识条目（summary 存答案正文，keywords 存匹配词）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `kg_entity` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '知识实体ID',
    `entity_type` VARCHAR(16)  NOT NULL COMMENT 'SPECIES/HABITAT/FOOD/CATEGORY/OBSERVATION/KNOWLEDGE',
    `ref_id`      BIGINT       DEFAULT NULL COMMENT '外部实体ID，物种指向 bio_species.id',
    `name`        VARCHAR(128) NOT NULL COMMENT '显示名称',
    `summary`     VARCHAR(2000) DEFAULT NULL COMMENT '摘要；KNOWLEDGE 类型存答案正文',
    `keywords`    VARCHAR(255) DEFAULT NULL COMMENT '关键词，逗号分隔，仅 KNOWLEDGE 使用',
    `topic`       VARCHAR(16)  DEFAULT NULL COMMENT '问答主题：SPECIES/IMAGE/OBSERVE/PLATFORM',
    `source`      VARCHAR(255) DEFAULT NULL COMMENT '资料来源，可追溯',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 有效 0 停用',
    `is_deleted`  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_kg_entity_type` (`entity_type`, `status`),
    KEY `idx_kg_entity_ref` (`ref_id`),
    KEY `idx_kg_entity_topic` (`topic`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识实体（图谱节点/问答知识）';

-- -----------------------------------------------------------------------------
-- 2. 知识关系（三元组）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `kg_relation` (
    `id`         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '关系ID',
    `subject_id` BIGINT      NOT NULL COMMENT '主体 kg_entity.id',
    `predicate`  VARCHAR(32) NOT NULL COMMENT 'HABITAT/FOOD/CLASSIFY/OBSERVED_AT/RELATED',
    `object_id`  BIGINT      NOT NULL COMMENT '客体 kg_entity.id',
    `weight`     INT         NOT NULL DEFAULT 1 COMMENT '关系强度，控制图谱连线粗细',
    `source`     VARCHAR(255) DEFAULT NULL COMMENT '关系来源',
    `status`     TINYINT     NOT NULL DEFAULT 1 COMMENT '1 有效 0 待审核/停用',
    `is_deleted` TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_kg_relation_triple` (`subject_id`, `predicate`, `object_id`),
    KEY `idx_kg_relation_subject` (`subject_id`, `status`),
    KEY `idx_kg_relation_object` (`object_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识关系三元组';

-- -----------------------------------------------------------------------------
-- 3. 问答会话
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `qa_chat_session` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT       NOT NULL COMMENT '提问用户',
    `title`      VARCHAR(128) NOT NULL DEFAULT '新会话' COMMENT '取首个问题前 20 字',
    `is_deleted` TINYINT      NOT NULL DEFAULT 0,
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_qa_session_user` (`user_id`, `is_deleted`, `updated_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知道问答会话';

-- -----------------------------------------------------------------------------
-- 4. 问答消息
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `qa_chat_message` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT,
    `session_id`  BIGINT      NOT NULL,
    `role`        VARCHAR(16) NOT NULL COMMENT 'USER/ASSISTANT',
    `content`     TEXT        NOT NULL COMMENT '问题或回答正文',
    `answer_mode` VARCHAR(16) DEFAULT NULL COMMENT 'MATCHED/NO_MATCH，仅 ASSISTANT 有值',
    `mock_flag`   TINYINT     NOT NULL DEFAULT 0 COMMENT '1 模板/模拟回答，0 外部模型',
    `is_deleted`  TINYINT     NOT NULL DEFAULT 0,
    `created_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_qa_msg_session` (`session_id`, `is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知道问答消息';

-- -----------------------------------------------------------------------------
-- 5. 回答溯源
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `qa_answer_reference` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT,
    `message_id` BIGINT       NOT NULL COMMENT '回答消息ID',
    `ref_type`   VARCHAR(16)  NOT NULL COMMENT 'ENTITY（kg_entity）/SPECIES',
    `ref_id`     BIGINT       NOT NULL COMMENT '被引用实体ID，必须真实存在',
    `ref_title`  VARCHAR(128) NOT NULL COMMENT '引用条目名称',
    `ref_url`    VARCHAR(255) DEFAULT NULL COMMENT '站内跳转路径',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_qa_ref_message` (`message_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='回答引用溯源';
