-- ============================================================================
-- 森知平台 — M4 识图 / 知音 / 样本中心 演示种子数据
--
-- 归属模块：M4（feature-identify-sample）
-- 依赖：sql/01_schema.sql（sys_user、sys_file）、sql/data/01_auth_seed.sql（用户 1..9）、
--       sql/m4_identify_sample.sql（M4 三表）
--
-- 说明：
--   1. 固定主键区间（文件 101-106、任务 1001-1003、结果 2001-2004、样本 3001-3003），
--      重复执行前先按区间清理，保证幂等。
--   2. sys_file 由 M1 维护，这里只为联调造演示媒体记录；真实上传仍走 M1 FileService。
--   3. bio_species 尚未建表，样本的 species_id 暂为空（待鉴定），待 M2 物种数据就绪后回填。
-- ============================================================================

USE `senzhi_db`;
SET NAMES utf8mb4;

-- 清理顺序：样本 → 候选结果 → 任务 → 文件（外键 ON DELETE RESTRICT，必须先子后父）
DELETE FROM `bio_species_sample` WHERE `id` BETWEEN 3001 AND 3099;
DELETE FROM `ai_identify_result` WHERE `id` BETWEEN 2001 AND 2099;
DELETE FROM `ai_identify_task` WHERE `id` BETWEEN 1001 AND 1099;
DELETE FROM `sys_file` WHERE `id` BETWEEN 101 AND 199;

-- ----------------------------------------------------------------------------
-- 演示媒体文件（sys_file）
-- ----------------------------------------------------------------------------
INSERT INTO `sys_file`
    (`id`, `original_name`, `stored_name`, `storage_path`, `file_ext`, `mime_type`, `media_category`,
     `file_size`, `sha256_hash`, `access_scope`, `org_id`, `uploader_id`)
VALUES
    (101, '银杏.jpg', 'm4-demo-ginkgo.jpg', 'upload/2026/12/m4-demo-ginkgo.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     245760, NULL, 'PRIVATE', NULL, 1),
    (102, '喜鹊.jpg', 'm4-demo-magpie.jpg', 'upload/2026/12/m4-demo-magpie.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     198400, NULL, 'PRIVATE', NULL, 1),
    (103, '无人机样区.jpg', 'm4-demo-drone.jpg', 'upload/2026/12/m4-demo-drone.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     524288, NULL, 'PRIVATE', NULL, 1),
    (104, '大山雀.wav', 'm4-demo-tit.wav', 'upload/2026/12/m4-demo-tit.wav', 'wav', 'audio/wav', 'AUDIO',
     512000, NULL, 'PRIVATE', NULL, 1),
    (105, '乌鸫.mp3', 'm4-demo-blackbird.mp3', 'upload/2026/12/m4-demo-blackbird.mp3', 'mp3', 'audio/mpeg', 'AUDIO',
     480000, NULL, 'PRIVATE', NULL, 1),
    (106, '未知叶片.jpg', 'm4-demo-unknown-leaf.jpg', 'upload/2026/12/m4-demo-unknown-leaf.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     176128, NULL, 'PRIVATE', NULL, 1);

-- ----------------------------------------------------------------------------
-- 识别任务（ai_identify_task）：两条成功 + 一条失败（可演示重试）
-- ----------------------------------------------------------------------------
INSERT INTO `ai_identify_task`
    (`id`, `user_id`, `file_id`, `identify_type`, `status`, `engine`, `mock_flag`, `target_count`,
     `retry_of_task_id`, `started_at`, `finished_at`, `error_msg`, `created_at`)
VALUES
    (1001, 1, 101, 'PLANT', 'SUCCESS', 'MOCK', 1, NULL, NULL,
     '2026-12-01 09:15:01', '2026-12-01 09:15:03', NULL, '2026-12-01 09:15:01'),
    (1002, 1, 104, 'AUDIO', 'SUCCESS', 'MOCK', 1, NULL, NULL,
     '2026-12-01 10:20:11', '2026-12-01 10:20:12', NULL, '2026-12-01 10:20:11'),
    (1003, 1, 103, 'DRONE_COUNT', 'FAILED', 'MOCK', 1, 12, NULL,
     '2026-12-02 15:02:30', '2026-12-02 15:02:31', '模拟接口超时：演示失败注入，可点击重试',
     '2026-12-02 15:02:30');

-- ----------------------------------------------------------------------------
-- 识别候选结果（ai_identify_result）
-- ----------------------------------------------------------------------------
INSERT INTO `ai_identify_result`
    (`id`, `task_id`, `rank_no`, `species_id`, `species_name`, `latin_name`, `score`, `bbox_json`,
     `individual_code`, `extra_json`)
VALUES
    (2001, 1001, 1, NULL, '银杏', 'Ginkgo biloba', 98.20, NULL, NULL,
     '{"mock":true,"evidence":"扇形叶脉，秋季金黄"}'),
    (2002, 1001, 2, NULL, '其他植物', NULL, 1.80, NULL, NULL, '{"mock":true}'),
    (2003, 1002, 1, NULL, '大山雀', 'Parus cinereus', 94.60, NULL, NULL,
     '{"mock":true,"evidence":"双音节哨音，音高约 4kHz"}'),
    (2004, 1002, 2, NULL, '远东山雀', 'Parus minor', 5.40, NULL, NULL, '{"mock":true}');

-- ----------------------------------------------------------------------------
-- 样本（bio_species_sample）：识别转存 2 条 + 直接上传 1 条，均待鉴定
-- ----------------------------------------------------------------------------
INSERT INTO `bio_species_sample`
    (`id`, `species_id`, `file_id`, `sample_type`, `source_type`, `identify_task_id`, `observation_id`,
     `observer_id`, `collected_at`, `remark`, `created_by`, `created_at`)
VALUES
    (3001, NULL, 101, 'IMAGE', 'IDENTIFY', 1001, NULL, 1,
     '2026-12-01 09:16:00', '植物识别结果转存，待 M2 物种数据就绪后回填 species_id', 1, '2026-12-01 09:16:00'),
    (3002, NULL, 104, 'AUDIO', 'IDENTIFY', 1002, NULL, 1,
     '2026-12-01 10:21:00', '鸟鸣辨识结果转存', 1, '2026-12-01 10:21:00'),
    (3003, NULL, 105, 'AUDIO', 'UPLOAD', NULL, NULL, 1,
     '2026-12-02 08:40:00', '清晨林间直接录制，尚未辨识', 1, '2026-12-02 08:40:00');
