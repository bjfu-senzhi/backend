-- ============================================================================
-- 森知平台 — M4 识图 / 知音 / 样本中心 演示种子数据
--
-- 归属模块：M4（feature-identify-sample）
-- 依赖：sql/01_schema.sql（sys_user、sys_file）、sql/data/01_auth_seed.sql（用户 1..9）、
--       sql/data/02_species_seed.sql（物种 1..31）、sql/m4_identify_sample.sql（M4 三表）
--
-- 说明：
--   1. 固定主键区间（文件 101-140、任务 1001-1003、结果 2001-2004、样本 3001-3040），
--      重复执行前先按区间清理，保证幂等。
--   2. sys_file 由 M1 维护，这里只为联调造演示媒体记录；真实上传仍走 M1 FileService。
--   3. 样本覆盖 20 条图像 + 20 条音频，多数已关联 M2 物种，另留 4 条待鉴定用于演示“补种”。
--   4. 统计口径演示：图像 20、音频 20、待鉴定 6，按物种×介质聚合可直接对照。
-- ============================================================================

USE `senzhi_db`;
SET NAMES utf8mb4;

-- 清理顺序：样本 → 候选结果 → 任务 → 文件（外键 ON DELETE RESTRICT，必须先子后父）
DELETE FROM `bio_species_sample` WHERE `id` BETWEEN 3001 AND 3099;
-- 候选结果按 task_id 删：演示跑出来的任务（1004 以后）结果 ID 不在 2001-2099 区间
DELETE FROM `ai_identify_result` WHERE `task_id` BETWEEN 1001 AND 1099;
-- 自关联 retry_of_task_id 会阻止同表批量删除，先删重试任务再删其余
DELETE FROM `ai_identify_task` WHERE `retry_of_task_id` IS NOT NULL AND `id` BETWEEN 1001 AND 1099;
DELETE FROM `ai_identify_task` WHERE `id` BETWEEN 1001 AND 1099;
DELETE FROM `sys_file` WHERE `id` BETWEEN 101 AND 199;

-- ----------------------------------------------------------------------------
-- 演示媒体文件（sys_file）：图像 id 101/102/103/106 与 107-122 共 20 张；音频 id 104/105 与 123-140 共 20 段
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
     176128, NULL, 'PRIVATE', NULL, 1),
    (107, '苹果.jpg', 'm4-demo-apple.jpg', 'upload/2026/12/m4-demo-apple.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     233472, NULL, 'PRIVATE', NULL, 2),
    (108, '油松.jpg', 'm4-demo-chinese-pine.jpg', 'upload/2026/12/m4-demo-chinese-pine.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     301056, NULL, 'PRIVATE', NULL, 2),
    (109, '侧柏.png', 'm4-demo-arborvitae.png', 'upload/2026/12/m4-demo-arborvitae.png', 'png', 'image/png', 'IMAGE',
     288768, NULL, 'PRIVATE', NULL, 2),
    (110, '刺槐.jpg', 'm4-demo-locust.jpg', 'upload/2026/12/m4-demo-locust.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     210944, NULL, 'PRIVATE', NULL, 3),
    (111, '月季.jpg', 'm4-demo-chinese-rose.jpg', 'upload/2026/12/m4-demo-chinese-rose.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     256000, NULL, 'PRIVATE', NULL, 3),
    (112, '荷花.jpg', 'm4-demo-lotus.jpg', 'upload/2026/12/m4-demo-lotus.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     327680, NULL, 'PRIVATE', NULL, 3),
    (113, '牡丹.jpg', 'm4-demo-tree-peony.jpg', 'upload/2026/12/m4-demo-tree-peony.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     344064, NULL, 'PRIVATE', NULL, 3),
    (114, '海棠.jpg', 'm4-demo-crabapple.jpg', 'upload/2026/12/m4-demo-crabapple.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     221184, NULL, 'PRIVATE', NULL, 2),
    (115, '桃.webp', 'm4-demo-peach.webp', 'upload/2026/12/m4-demo-peach.webp', 'webp', 'image/webp', 'IMAGE',
     165888, NULL, 'PRIVATE', NULL, 4),
    (116, '梅.jpg', 'm4-demo-plum.jpg', 'upload/2026/12/m4-demo-plum.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     190464, NULL, 'PRIVATE', NULL, 4),
    (117, '大豆.jpg', 'm4-demo-soybean.jpg', 'upload/2026/12/m4-demo-soybean.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     147456, NULL, 'PRIVATE', NULL, 4),
    (118, '水稻.jpg', 'm4-demo-rice.jpg', 'upload/2026/12/m4-demo-rice.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     312320, NULL, 'PRIVATE', NULL, 4),
    (119, '玉米.jpg', 'm4-demo-maize.jpg', 'upload/2026/12/m4-demo-maize.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     298496, NULL, 'PRIVATE', NULL, 4),
    (120, '大熊猫.jpg', 'm4-demo-giant-panda.jpg', 'upload/2026/12/m4-demo-giant-panda.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     454656, NULL, 'PRIVATE', NULL, 5),
    (121, '褐马鸡.jpg', 'm4-demo-brown-eared-pheasant.jpg', 'upload/2026/12/m4-demo-brown-eared-pheasant.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     421888, NULL, 'PRIVATE', NULL, 5),
    (122, '东北虎.jpg', 'm4-demo-siberian-tiger.jpg', 'upload/2026/12/m4-demo-siberian-tiger.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     487424, NULL, 'PRIVATE', NULL, 5),
    (123, '喜鹊鸣声.wav', 'm4-demo-magpie-call.wav', 'upload/2026/12/m4-demo-magpie-call.wav', 'wav', 'audio/wav', 'AUDIO',
     614400, NULL, 'PRIVATE', NULL, 9),
    (124, '麻雀鸣声.wav', 'm4-demo-sparrow-call.wav', 'upload/2026/12/m4-demo-sparrow-call.wav', 'wav', 'audio/wav', 'AUDIO',
     524288, NULL, 'PRIVATE', NULL, 1),
    (125, '丹顶鹤鸣声.mp3', 'm4-demo-red-crowned-crane.mp3', 'upload/2026/12/m4-demo-red-crowned-crane.mp3', 'mp3', 'audio/mpeg', 'AUDIO',
     786432, NULL, 'PRIVATE', NULL, 2),
    (126, '褐马鸡鸣声.wav', 'm4-demo-pheasant-call.wav', 'upload/2026/12/m4-demo-pheasant-call.wav', 'wav', 'audio/wav', 'AUDIO',
     655360, NULL, 'PRIVATE', NULL, 3),
    (127, '中华蟾蜍鸣声.mp3', 'm4-demo-toad-call.mp3', 'upload/2026/12/m4-demo-toad-call.mp3', 'mp3', 'audio/mpeg', 'AUDIO',
     409600, NULL, 'PRIVATE', NULL, 5),
    (128, '狼嚎.mp3', 'm4-demo-wolf-howl.mp3', 'upload/2026/12/m4-demo-wolf-howl.mp3', 'mp3', 'audio/mpeg', 'AUDIO',
     737280, NULL, 'PRIVATE', NULL, 4),
    (129, '雪豹低吼.wav', 'm4-demo-snow-leopard.wav', 'upload/2026/12/m4-demo-snow-leopard.wav', 'wav', 'audio/wav', 'AUDIO',
     688128, NULL, 'PRIVATE', NULL, 2),
    (130, '赤狐叫声.mp3', 'm4-demo-red-fox.mp3', 'upload/2026/12/m4-demo-red-fox.mp3', 'mp3', 'audio/mpeg', 'AUDIO',
     458752, NULL, 'PRIVATE', NULL, 5),
    (131, '川金丝猴叫声.wav', 'm4-demo-snub-nosed-monkey.wav', 'upload/2026/12/m4-demo-snub-nosed-monkey.wav', 'wav', 'audio/wav', 'AUDIO',
     720896, NULL, 'PRIVATE', NULL, 7),
    (132, '猕猴叫声.mp3', 'm4-demo-macaque.mp3', 'upload/2026/12/m4-demo-macaque.mp3', 'mp3', 'audio/mpeg', 'AUDIO',
     476160, NULL, 'PRIVATE', NULL, 8),
    (133, '豹猫叫声.wav', 'm4-demo-leopard-cat.wav', 'upload/2026/12/m4-demo-leopard-cat.wav', 'wav', 'audio/wav', 'AUDIO',
     540672, NULL, 'PRIVATE', NULL, 3),
    (134, '东北虎低吼.mp3', 'm4-demo-tiger-growl.mp3', 'upload/2026/12/m4-demo-tiger-growl.mp3', 'mp3', 'audio/mpeg', 'AUDIO',
     802816, NULL, 'PRIVATE', NULL, 1),
    (135, '大熊猫咩叫.wav', 'm4-demo-panda-bleat.wav', 'upload/2026/12/m4-demo-panda-bleat.wav', 'wav', 'audio/wav', 'AUDIO',
     634880, NULL, 'PRIVATE', NULL, 6),
    (136, '丹顶鹤齐鸣.mp3', 'm4-demo-crane-duet.mp3', 'upload/2026/12/m4-demo-crane-duet.mp3', 'mp3', 'audio/mpeg', 'AUDIO',
     753664, NULL, 'PRIVATE', NULL, 2),
    (137, '褐马鸡群鸣.wav', 'm4-demo-pheasant-flock.wav', 'upload/2026/12/m4-demo-pheasant-flock.wav', 'wav', 'audio/wav', 'AUDIO',
     671744, NULL, 'PRIVATE', NULL, 3),
    (138, '喜鹊警报声.mp3', 'm4-demo-magpie-alarm.mp3', 'upload/2026/12/m4-demo-magpie-alarm.mp3', 'mp3', 'audio/mpeg', 'AUDIO',
     589824, NULL, 'PRIVATE', NULL, 9),
    (139, '麻雀集群声.wav', 'm4-demo-sparrow-flock.wav', 'upload/2026/12/m4-demo-sparrow-flock.wav', 'wav', 'audio/wav', 'AUDIO',
     507904, NULL, 'PRIVATE', NULL, 1),
    (140, '蟾蜍雨后合唱.mp3', 'm4-demo-toad-chorus.mp3', 'upload/2026/12/m4-demo-toad-chorus.mp3', 'mp3', 'audio/mpeg', 'AUDIO',
     425984, NULL, 'PRIVATE', NULL, 5),
    -- 142 专门留给演示账号 user_demo（id=9）：属主是自己、且初始没有样本，
    -- 这样“保存观察→再保存一次仍是同一条”的幂等演示才能完整跑通（否则会撞上别人的样本）。
    (142, '答辩演示-自备照片.jpg', 'm4-demo-defense.jpg', 'upload/2026/12/m4-demo-defense.jpg', 'jpg', 'image/jpeg', 'IMAGE',
     233472, NULL, 'PRIVATE', NULL, 9);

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
-- 识别候选结果（ai_identify_result）：银杏已能关联 M2 物种（id=29）
-- ----------------------------------------------------------------------------
INSERT INTO `ai_identify_result`
    (`id`, `task_id`, `rank_no`, `species_id`, `species_name`, `latin_name`, `score`, `bbox_json`,
     `individual_code`, `extra_json`)
VALUES
    (2001, 1001, 1, 29, '银杏', 'Ginkgo biloba', 98.20, NULL, NULL,
     '{"mock":true,"evidence":"扇形叶脉，秋季金黄"}'),
    (2002, 1001, 2, NULL, '其他植物', NULL, 1.80, NULL, NULL, '{"mock":true}'),
    (2003, 1002, 1, NULL, '大山雀', 'Parus cinereus', 94.60, NULL, NULL,
     '{"mock":true,"evidence":"双音节哨音，音高约 4kHz"}'),
    (2004, 1002, 2, NULL, '远东山雀', 'Parus minor', 5.40, NULL, NULL, '{"mock":true}');

-- ----------------------------------------------------------------------------
-- 样本（bio_species_sample）：20 条图像 + 20 条音频，4 条待鉴定
-- ----------------------------------------------------------------------------
INSERT INTO `bio_species_sample`
    (`id`, `species_id`, `file_id`, `sample_type`, `source_type`, `identify_task_id`, `observation_id`,
     `observer_id`, `collected_at`, `remark`, `created_by`, `created_at`)
VALUES
    (3001, 29, 101, 'IMAGE', 'IDENTIFY', 1001, NULL, 1,
     '2026-12-01 09:16:00', '植物识别结果转存，已关联银杏', 1, '2026-12-01 09:16:00'),
    (3002, NULL, 104, 'AUDIO', 'IDENTIFY', 1002, NULL, 1,
     '2026-12-01 10:21:00', '鸟鸣辨识结果转存，待专家确认物种', 1, '2026-12-01 10:21:00'),
    (3003, NULL, 105, 'AUDIO', 'UPLOAD', NULL, NULL, 1,
     '2026-12-02 08:40:00', '清晨林间直接录制，尚未辨识', 1, '2026-12-02 08:40:00'),
    (3004, NULL, 103, 'IMAGE', 'UPLOAD', NULL, NULL, 1,
     '2026-12-02 15:30:00', '无人机样区截图，待人工框选计数', 1, '2026-12-02 15:30:00'),
    (3005, NULL, 106, 'IMAGE', 'UPLOAD', NULL, NULL, 9,
     '2026-12-03 09:05:00', '校园采集的未知阔叶，待鉴定', 9, '2026-12-03 09:05:00'),
    (3006, 9, 102, 'IMAGE', 'UPLOAD', NULL, NULL, 2,
     '2026-11-20 08:12:00', '操场边喜鹊取食', 2, '2026-11-20 08:12:00'),
    (3007, 16, 107, 'IMAGE', 'UPLOAD', NULL, NULL, 2,
     '2026-11-20 10:30:00', '果园苹果枝条', 2, '2026-11-20 10:30:00'),
    (3008, 30, 108, 'IMAGE', 'UPLOAD', NULL, NULL, 2,
     '2026-11-21 14:02:00', '林场油松针叶特写', 2, '2026-11-21 14:02:00'),
    (3009, 31, 109, 'IMAGE', 'UPLOAD', NULL, NULL, 3,
     '2026-11-21 15:20:00', '侧柏鳞叶与球果', 3, '2026-11-21 15:20:00'),
    (3010, 21, 110, 'IMAGE', 'UPLOAD', NULL, NULL, 3,
     '2026-11-22 09:41:00', '刺槐羽状复叶', 3, '2026-11-22 09:41:00'),
    (3011, 20, 111, 'IMAGE', 'UPLOAD', NULL, NULL, 3,
     '2026-11-22 11:15:00', '月季花冠', 3, '2026-11-22 11:15:00'),
    (3012, 26, 112, 'IMAGE', 'UPLOAD', NULL, NULL, 4,
     '2026-11-23 08:55:00', '荷塘荷花', 4, '2026-11-23 08:55:00'),
    (3013, 28, 113, 'IMAGE', 'UPLOAD', NULL, NULL, 4,
     '2026-11-23 10:40:00', '牡丹花期记录', 4, '2026-11-23 10:40:00'),
    (3014, 17, 114, 'IMAGE', 'UPLOAD', NULL, NULL, 4,
     '2026-11-24 09:10:00', '海棠果实', 4, '2026-11-24 09:10:00'),
    (3015, 18, 115, 'IMAGE', 'UPLOAD', NULL, NULL, 5,
     '2026-11-24 13:25:00', '桃树新梢', 5, '2026-11-24 13:25:00'),
    (3016, 19, 116, 'IMAGE', 'UPLOAD', NULL, NULL, 5,
     '2026-11-25 08:30:00', '梅枝冬芽', 5, '2026-11-25 08:30:00'),
    (3017, 22, 117, 'IMAGE', 'UPLOAD', NULL, NULL, 5,
     '2026-11-25 15:45:00', '大豆结荚期', 5, '2026-11-25 15:45:00'),
    (3018, 23, 118, 'IMAGE', 'UPLOAD', NULL, NULL, 6,
     '2026-11-26 09:20:00', '水稻抽穗', 6, '2026-11-26 09:20:00'),
    (3019, 25, 119, 'IMAGE', 'UPLOAD', NULL, NULL, 6,
     '2026-11-26 14:05:00', '玉米灌浆期', 6, '2026-11-26 14:05:00'),
    (3020, 6, 120, 'IMAGE', 'OBSERVATION', NULL, NULL, 7,
     '2026-11-27 10:15:00', '野外红外相机抓拍大熊猫', 7, '2026-11-27 10:15:00'),
    (3021, 12, 121, 'IMAGE', 'OBSERVATION', NULL, NULL, 7,
     '2026-11-27 16:30:00', '褐马鸡林下觅食', 7, '2026-11-27 16:30:00'),
    (3022, 1, 122, 'IMAGE', 'OBSERVATION', NULL, NULL, 8,
     '2026-11-28 07:50:00', '东北虎巡视领地', 8, '2026-11-28 07:50:00'),
    (3023, 9, 123, 'AUDIO', 'UPLOAD', NULL, NULL, 9,
     '2026-11-28 06:40:00', '喜鹊晨鸣', 9, '2026-11-28 06:40:00'),
    (3024, 10, 124, 'AUDIO', 'UPLOAD', NULL, NULL, 1,
     '2026-11-28 07:05:00', '麻雀集群鸣叫', 1, '2026-11-28 07:05:00'),
    (3025, 11, 125, 'AUDIO', 'UPLOAD', NULL, NULL, 2,
     '2026-11-29 05:55:00', '丹顶鹤对鸣', 2, '2026-11-29 05:55:00'),
    (3026, 12, 126, 'AUDIO', 'UPLOAD', NULL, NULL, 3,
     '2026-11-29 08:20:00', '褐马鸡求偶鸣声', 3, '2026-11-29 08:20:00'),
    (3027, 14, 127, 'AUDIO', 'UPLOAD', NULL, NULL, 5,
     '2026-11-29 20:10:00', '雨后蟾蜍鸣声', 5, '2026-11-29 20:10:00'),
    (3028, 4, 128, 'AUDIO', 'UPLOAD', NULL, NULL, 4,
     '2026-11-30 22:30:00', '夜间狼嚎', 4, '2026-11-30 22:30:00'),
    (3029, 2, 129, 'AUDIO', 'UPLOAD', NULL, NULL, 2,
     '2026-11-30 23:15:00', '雪豹低吼', 2, '2026-11-30 23:15:00'),
    (3030, 5, 130, 'AUDIO', 'UPLOAD', NULL, NULL, 5,
     '2026-12-01 19:40:00', '赤狐警戒叫声', 5, '2026-12-01 19:40:00'),
    (3031, 7, 131, 'AUDIO', 'UPLOAD', NULL, NULL, 7,
     '2026-12-01 21:05:00', '川金丝猴群体叫声', 7, '2026-12-01 21:05:00'),
    (3032, 8, 132, 'AUDIO', 'UPLOAD', NULL, NULL, 8,
     '2026-12-02 09:35:00', '猕猴争斗叫声', 8, '2026-12-02 09:35:00'),
    (3033, 3, 133, 'AUDIO', 'UPLOAD', NULL, NULL, 3,
     '2026-12-02 22:20:00', '豹猫夜间叫声', 3, '2026-12-02 22:20:00'),
    (3034, 1, 134, 'AUDIO', 'UPLOAD', NULL, NULL, 1,
     '2026-12-03 05:45:00', '东北虎低吼', 1, '2026-12-03 05:45:00'),
    (3035, 6, 135, 'AUDIO', 'UPLOAD', NULL, NULL, 6,
     '2026-12-03 11:10:00', '大熊猫咩叫', 6, '2026-12-03 11:10:00'),
    (3036, 11, 136, 'AUDIO', 'UPLOAD', NULL, NULL, 2,
     '2026-12-03 16:25:00', '丹顶鹤齐鸣', 2, '2026-12-03 16:25:00'),
    (3037, 12, 137, 'AUDIO', 'UPLOAD', NULL, NULL, 3,
     '2026-12-04 07:30:00', '褐马鸡群鸣', 3, '2026-12-04 07:30:00'),
    (3038, 9, 138, 'AUDIO', 'UPLOAD', NULL, NULL, 9,
     '2026-12-04 08:05:00', '喜鹊警报声', 9, '2026-12-04 08:05:00'),
    (3039, 10, 139, 'AUDIO', 'UPLOAD', NULL, NULL, 1,
     '2026-12-04 08:40:00', '麻雀集群嘈杂声', 1, '2026-12-04 08:40:00'),
    (3040, 14, 140, 'AUDIO', 'UPLOAD', NULL, NULL, 5,
     '2026-12-04 19:55:00', '蟾蜍雨后合唱', 5, '2026-12-04 19:55:00');
