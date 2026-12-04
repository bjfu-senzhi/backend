-- ============================================================================
-- 森知野生动植物识别与知识服务平台 — M4 识图 / 知音 / 样本中心 建表脚本（草案）
--
-- 归属模块：M4（feature-identify-sample）
-- 独享写入表：ai_identify_task、ai_identify_result、bio_species_sample
--
-- 使用方式（M1 尚未并入 01_schema.sql 前，本地联调可直接执行）：
--   mysql -u root -p123456 --default-character-set=utf8mb4 senzhi_db < sql/m4_identify_sample.sql
--
-- 说明：
--   1. 本文件为 M4 建表草案，评审通过后由 M1 按外键依赖顺序并入 sql/01_schema.sql，
--      本文件届时删除，避免同一张表出现两处 DDL。
--   2. 只对已存在的 sys_user / sys_file 建外键；bio_species 由 M2 维护且尚未建表，
--      species_id 暂按逻辑关联处理，待 M2 DDL 合并后再补外键。
--   3. 全组约定：BIGINT UNSIGNED 主键、created_at / updated_at、is_deleted 逻辑删除、
--      历史关联数据一律 ON DELETE RESTRICT，禁止级联物理删除。
-- ============================================================================

USE `senzhi_db`;
SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. ai_identify_task：识别任务表（M4 独享写入）
--    一次上传 + 一次“开始识别” = 一条任务；重试新建任务并以 retry_of_task_id 关联，
--    原始任务及结果不覆盖，便于追溯。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ai_identify_task` (
    `id`                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '识别任务主键ID',
    `user_id`           BIGINT UNSIGNED NOT NULL COMMENT '发起识别的用户ID（关联 sys_user.id）',
    `file_id`           BIGINT UNSIGNED NOT NULL COMMENT '被识别文件ID（关联 sys_file.id）',
    `identify_type`     VARCHAR(32)     NOT NULL COMMENT '识别类型：ANIMAL动物识别/PLANT植物识别/INDIVIDUAL个体比对/DRONE_COUNT无人机计数/AUDIO声音辨识',
    `status`            VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT '任务状态：PENDING待处理/PROCESSING处理中/SUCCESS成功/FAILED失败',
    `engine`            VARCHAR(32)     NOT NULL DEFAULT 'MOCK' COMMENT '识别引擎：MOCK本地模拟/REMOTE外部接口',
    `mock_flag`         TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '结果是否来自模拟模式：1模拟，0真实接口（前端必须显著标注）',
    `target_count`      INT UNSIGNED    NULL     COMMENT '目标数量（仅 DRONE_COUNT 有值；其余类型为空）',
    `retry_of_task_id`  BIGINT UNSIGNED NULL     COMMENT '重试来源任务ID（自关联 ai_identify_task.id，首轮为空）',
    `started_at`        DATETIME        NULL     COMMENT '开始处理时间',
    `finished_at`       DATETIME        NULL     COMMENT '处理结束时间（成功或失败均记录）',
    `error_msg`         VARCHAR(512)    NULL     COMMENT '失败原因摘要（成功时为空，禁止写入堆栈与密钥）',
    `is_deleted`        TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0正常，1已删除',
    `created_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '任务创建时间',
    `updated_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_task_user_created` (`user_id`, `created_at`),
    KEY `idx_ai_task_file` (`file_id`),
    KEY `idx_ai_task_status` (`status`),
    KEY `idx_ai_task_retry` (`retry_of_task_id`),
    CONSTRAINT `fk_ai_task_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_ai_task_file` FOREIGN KEY (`file_id`) REFERENCES `sys_file` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_ai_task_retry` FOREIGN KEY (`retry_of_task_id`) REFERENCES `ai_identify_task` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 识别任务表';

-- ----------------------------------------------------------------------------
-- 2. ai_identify_result：识别候选结果表（M4 独享写入）
--    一行 = 一个候选物种 / 一个计数目标；同一任务按 rank_no 升序展示。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ai_identify_result` (
    `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '结果主键ID',
    `task_id`          BIGINT UNSIGNED NOT NULL COMMENT '所属识别任务ID（关联 ai_identify_task.id）',
    `rank_no`          INT UNSIGNED    NOT NULL DEFAULT 1 COMMENT '候选排序号（1 为主候选，升序）',
    `species_id`       BIGINT UNSIGNED NULL     COMMENT '候选物种ID（关联 bio_species.id；未识别/未知物种时为空）',
    `species_name`     VARCHAR(128)    NULL     COMMENT '候选物种中文名快照（物种改名后仍可追溯）',
    `latin_name`       VARCHAR(128)    NULL     COMMENT '候选物种学名快照',
    `score`            DECIMAL(5,2)    NOT NULL DEFAULT 0.00 COMMENT '置信度分值（0.00-100.00，展示为百分数）',
    `bbox_json`        JSON            NULL     COMMENT '目标框/计数框坐标（JSON 数组，元素含 x/y/w/h，仅计数与个体比对使用）',
    `individual_code`  VARCHAR(64)     NULL     COMMENT '个体编号（仅个体比对任务使用，如 A-001）',
    `extra_json`       JSON            NULL     COMMENT '引擎返回的补充信息（如声谱标注明细），不得含密钥',
    `is_deleted`       TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0正常，1已删除',
    `created_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_result_task_rank` (`task_id`, `rank_no`),
    KEY `idx_ai_result_species` (`species_id`),
    CONSTRAINT `fk_ai_result_task` FOREIGN KEY (`task_id`) REFERENCES `ai_identify_task` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 识别候选结果表';

-- ----------------------------------------------------------------------------
-- 3. bio_species_sample：物种样本中心表（M4 独享写入）
--    一份媒体附件只允许对应一条样本（UNIQUE file_id）；上传/识别任务本身不算样本，
--    只有“保存观察 / 转存样本”才落库。species_id 为空即“待鉴定”。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bio_species_sample` (
    `id`                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '样本主键ID',
    `species_id`        BIGINT UNSIGNED NULL     COMMENT '关联物种ID（关联 bio_species.id；待鉴定时为空）',
    `file_id`           BIGINT UNSIGNED NOT NULL COMMENT '样本媒体文件ID（关联 sys_file.id，全表唯一）',
    `sample_type`       VARCHAR(16)     NOT NULL COMMENT '样本介质类型：IMAGE图像/AUDIO音频',
    `source_type`       VARCHAR(16)     NOT NULL DEFAULT 'UPLOAD' COMMENT '样本来源：UPLOAD直接上传/IDENTIFY识别转存/OBSERVATION现场观察转存',
    `identify_task_id`  BIGINT UNSIGNED NULL     COMMENT '来源识别任务ID（source_type=IDENTIFY 时有值）',
    `observation_id`    BIGINT UNSIGNED NULL     COMMENT '来源现场观察ID（M8 field_observation.id，逻辑关联，待 M8 建表后补外键）',
    `observer_id`       BIGINT UNSIGNED NULL     COMMENT '观察/拍摄人ID（关联 sys_user.id，可空）',
    `collected_at`      DATETIME        NULL     COMMENT '采集时间（可空，缺省取创建时间）',
    `remark`            VARCHAR(255)    NULL     COMMENT '备注（如拍摄地点描述、复核说明）',
    `created_by`        BIGINT UNSIGNED NOT NULL COMMENT '样本录入人ID（关联 sys_user.id）',
    `is_deleted`        TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0正常，1已删除',
    `created_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_bio_sample_file` (`file_id`),
    KEY `idx_bio_sample_species_type` (`species_id`, `sample_type`, `is_deleted`),
    KEY `idx_bio_sample_source` (`source_type`, `is_deleted`),
    KEY `idx_bio_sample_observer` (`observer_id`),
    KEY `idx_bio_sample_task` (`identify_task_id`),
    CONSTRAINT `fk_bio_sample_file` FOREIGN KEY (`file_id`) REFERENCES `sys_file` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_bio_sample_creator` FOREIGN KEY (`created_by`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物种样本中心表';
