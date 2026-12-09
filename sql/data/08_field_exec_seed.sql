-- ============================================================================
-- 森知平台 — M8 现场执行模块初始化数据（种子脚本）
-- 责任模块：M8 (feature-field-exec) / 负责人：丁淇安、李海波
-- 适用环境：MySQL 8.0+ | 依赖 08_field_exec_schema.sql、07_org_area_plan_seed.sql
--           02_species_seed.sql、05_m4_identify_sample.sql、01_auth_seed.sql
--
-- 课设硬性指标（sql/data/README.md 规定）：
--   ≥20 条观察记录、地面 GPS 到达核验与人工补位例外记录、无人机架次、成果验收记录
--
-- 演示主线（用一个连贯故事串起所有页面，老师打开就有东西看）：
--   任务 401（A单位核心样区地面走查，作业员 user_id=4）：
--     点位 501/502 GPS 实测到达 → 503 精度不足转人工补位并留例外 → 504 选做点
--     → 关联 22 条观察记录（含待鉴定、草稿、需补正、已通过多状态）
--     → 提交成果验收，管理者 3 验收通过
--   任务 402（A单位北区无人机巡查）：3 个架次 → 验收需补正 → 补正后通过（保留历史）
--   任务 403（南区地面复核）+ 404（B单位巡护）：跨单位数据隔离演示
--
-- 业务红线（务必与代码一致，改数据时不要破坏）：
--   1. 坐标统一 WGS84 十进制度，DECIMAL(9,6) 六位小数。
--   2. 原始实测值 measure_* 与人工修正值 corrected_* 分开存；
--      人工补位 is_manual_override=1 时 is_gps_actual 必须=0，in_range 不得仅凭修正值置 1。
--   3. 位置来源 source 区分 GPS_SYSTEM / MAP_PICK / MANUAL / SIMULATED，
--      测试模拟必须显式标注 SIMULATED，不能冒充 GPS 实测。
--   4. 未到达、精度不足、材料不足不得判成功；验收前必到点须完成或有批准的例外结论。
--   5. 退回须有具体意见，补正保留原提交历史（prev_acceptance_id 指向旧记录）。
--
-- 执行方式：可重复执行（全部用 ON DUPLICATE KEY UPDATE，按固定 ID 覆盖）。
-- ============================================================================

USE `senzhi_db`;
SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. field_gps_check_log：GPS 到达核验日志（12 条）
--    覆盖：GPS 实测到达 / 未到达 / 精度不足 / 人工补位例外 / 地图选点 / 测试模拟
--    计划点坐标取自 07_org_area_plan_seed.sql 的 field_survey_site（501~512）
-- ----------------------------------------------------------------------------
INSERT INTO `field_gps_check_log`
(`id`,`task_id`,`site_id`,`executor_id`,`unit_id`,
 `measure_lng`,`measure_lat`,`accuracy_meters`,`locate_time`,`coordinate_system`,
 `source`,`is_gps_actual`,`corrected_lng`,`corrected_lat`,`is_manual_override`,`override_reason`,
 `radius_meters`,`distance_meters`,`in_range`,`check_result`,`exception_status`,`is_deleted`)
VALUES
-- 501 核心区入口(116.346000,39.996000)：GPS 实测进入 50m 半径，到达
(601,401,501,4,101, 116.345920,39.996140, 6.50,'2026-12-08 08:12:30','WGS84',
 'GPS_SYSTEM',1,NULL,NULL,0,NULL, 50.00, 16.80,1,'ARRIVED','NONE',0),
-- 502 核心区溪流(116.348000,39.999000)：GPS 实测到达，精度 9m
(602,401,502,4,101, 116.348110,39.998950, 9.20,'2026-12-08 08:41:05','WGS84',
 'GPS_SYSTEM',1,NULL,NULL,0,NULL, 50.00,  7.30,1,'ARRIVED','NONE',0),
-- 503 核心区北坡(116.352000,40.003000)：精度 62m 不满足任务要求 → LOW_ACCURACY，不判到达
(603,401,503,4,101, 116.351870,40.002910, 62.00,'2026-12-08 09:20:18','WGS84',
 'GPS_SYSTEM',1,NULL,NULL,0,NULL, 80.00, 11.20,0,'LOW_ACCURACY','NONE',0),
-- 503 同一计划点：重新定位仍失败，转人工补位。原始实测值保留，修正值另存；
--     is_gps_actual=0、in_range=0，绝不冒充 GPS 实测到达，交管理者审批例外
(604,401,503,4,101, 116.351870,40.002910, 62.00,'2026-12-08 09:26:42','WGS84',
 'MANUAL',0,116.352000,40.003000,1,'林内树冠遮挡，连续3次定位精度均超过60米，依据纸质地形图人工补位，申请例外',
  80.00, 11.20,0,'EXCEPTION','APPROVED',0),
-- 505 核心区东界(116.354000,40.001000)：GPS 实测，距点位 78m 超出 50m 半径 → 未到达
(605,401,505,4,101, 116.353120,40.000870, 7.80,'2026-12-08 10:05:33','WGS84',
 'GPS_SYSTEM',1,NULL,NULL,0,NULL, 50.00, 78.40,0,'NOT_ARRIVED','NONE',0),
-- 505 重新走查后实测进入半径 → 到达（同一必到点允许多次核验，取通过结果）
(606,401,505,4,101, 116.353980,40.000960, 5.60,'2026-12-08 10:19:47','WGS84',
 'GPS_SYSTEM',1,NULL,NULL,0,NULL, 50.00,  4.60,1,'ARRIVED','NONE',0),
-- 402 北区起降点(116.362000,40.011000)：地图选点，非 GPS 实测，不判到达
(607,402,506,4,101, NULL,NULL,NULL,'2026-12-09 08:02:15','WGS84',
 'MAP_PICK',0,116.362000,40.011000,0,NULL, 30.00,NULL,NULL,'PENDING','NONE',0),
-- 402 北区样线终点(116.368000,40.014000)：测试模拟，显式标注 SIMULATED
(608,402,507,4,101, 116.367950,40.014030, 3.00,'2026-12-09 08:55:00','WGS84',
 'SIMULATED',0,NULL,NULL,0,'可重复演示用模拟坐标，非真实定位', 50.00, 5.80,1,'ARRIVED','NONE',0),
-- 403 南区西入口(116.362000,40.007000)：GPS 到达
(609,403,508,4,101, 116.362040,40.007080, 8.10,'2026-12-10 08:15:22','WGS84',
 'GPS_SYSTEM',1,NULL,NULL,0,NULL, 50.00,  9.40,1,'ARRIVED','NONE',0),
-- 403 南区中心点(116.365000,40.007500)：GPS 到达
(610,403,509,4,101, 116.364930,40.007450, 7.30,'2026-12-10 08:48:10','WGS84',
 'GPS_SYSTEM',1,NULL,NULL,0,NULL, 50.00,  8.10,1,'ARRIVED','NONE',0),
-- 404 B单位森林巡护起点(116.497000,40.197000)：另一单位作业员，数据隔离演示
(611,404,511,6,102, 116.497060,40.196940, 6.90,'2026-12-11 08:10:05','WGS84',
 'GPS_SYSTEM',1,NULL,NULL,0,NULL, 50.00,  7.60,1,'ARRIVED','NONE',0),
-- 404 B单位森林巡护终点(116.503000,40.203000)：GPS 到达
(612,404,512,6,102, 116.502950,40.203070, 5.40,'2026-12-11 09:32:40','WGS84',
 'GPS_SYSTEM',1,NULL,NULL,0,NULL, 50.00,  8.20,1,'ARRIVED','NONE',0)
ON DUPLICATE KEY UPDATE
 `task_id`=VALUES(`task_id`),`site_id`=VALUES(`site_id`),`executor_id`=VALUES(`executor_id`),`unit_id`=VALUES(`unit_id`),
 `measure_lng`=VALUES(`measure_lng`),`measure_lat`=VALUES(`measure_lat`),`accuracy_meters`=VALUES(`accuracy_meters`),
 `locate_time`=VALUES(`locate_time`),`source`=VALUES(`source`),`is_gps_actual`=VALUES(`is_gps_actual`),
 `corrected_lng`=VALUES(`corrected_lng`),`corrected_lat`=VALUES(`corrected_lat`),
 `is_manual_override`=VALUES(`is_manual_override`),`override_reason`=VALUES(`override_reason`),
 `radius_meters`=VALUES(`radius_meters`),`distance_meters`=VALUES(`distance_meters`),`in_range`=VALUES(`in_range`),
 `check_result`=VALUES(`check_result`),`exception_status`=VALUES(`exception_status`),`is_deleted`=VALUES(`is_deleted`);

-- ----------------------------------------------------------------------------
-- 2. 人工补位例外审核留痕（1 条，配合 08_field_exception_review.sql）
--    与上面 gps_check_id=604 的 APPROVED 结论一致，形成完整审计链
-- ----------------------------------------------------------------------------
INSERT INTO `field_gps_exception_review` (`gps_check_id`,`reviewer_id`,`decision`,`reason`,`reviewed_at`)
VALUES
(604,3,'APPROVED','已核对纸质地形图与现场说明，树冠遮挡属实，同意该点按人工补位计入例外，不标记为GPS实测',
 '2026-12-08 11:05:00')
ON DUPLICATE KEY UPDATE
 `reviewer_id`=VALUES(`reviewer_id`),`decision`=VALUES(`decision`),
 `reason`=VALUES(`reason`),`reviewed_at`=VALUES(`reviewed_at`);

-- ----------------------------------------------------------------------------
-- 3. field_observation：现场观察记录（22 条，满足 ≥20 硬性指标）
--    状态覆盖 DRAFT / SUBMITTED / NEED_FIX / APPROVED；
--    鉴定覆盖已确定物种 / 待鉴定（species_id 为空，tentative_species 填"待鉴定"）；
--    媒体样本关联 M4 的 bio_species_sample ID（3001~3013）
-- ----------------------------------------------------------------------------
INSERT INTO `field_observation`
(`id`,`task_id`,`task_snapshot_ver`,`zone_id`,`site_id`,`gps_check_id`,`executor_id`,`unit_id`,
 `observe_at`,`habitat`,`quantity`,`behavior_desc`,`tentative_species`,`species_id`,`identify_status`,
 `lng`,`lat`,`source`,`media_sample_ids`,`photo_count`,`audio_count`,
 `status`,`remark`,`is_deleted`)
VALUES
(7001,401,'V1',301,501,601,4,101,'2026-12-08 08:15:00','林缘灌丛',3,'在样区入口警戒巡视','喜鹊',9,'IDENTIFIED', 116.345920,39.996140,'GPS_SYSTEM','3006',2,0,'APPROVED','入口人为干扰记录',0),
(7002,401,'V1',301,501,601,4,101,'2026-12-08 08:18:00','林缘乔木',1,'树干取食痕迹','待鉴定',NULL,'PENDING', 116.345930,39.996150,'GPS_SYSTEM','3005',2,0,'APPROVED','未知啄木鸟痕迹，待专家鉴定',0),
(7003,401,'V1',301,502,602,4,101,'2026-12-08 08:43:00','溪流浅滩',2,'涉水觅食','丹顶鹤',11,'IDENTIFIED', 116.348110,39.998950,'GPS_SYSTEM',NULL,2,1,'APPROVED','溪流水质清澈，照片为现场新拍未转存M4',0),
(7004,401,'V1',301,502,602,4,101,'2026-12-08 08:47:00','溪边湿地',5,'集群鸣叫','麻雀',10,'IDENTIFIED', 116.348090,39.998970,'GPS_SYSTEM',NULL,1,1,'APPROVED','鸣声样本已存M4',0),
(7005,401,'V1',301,502,602,4,101,'2026-12-08 08:52:00','溪流石块',1,'静止晾翅','待鉴定',NULL,'PENDING', 116.348120,39.998920,'GPS_SYSTEM','3002',1,0,'SUBMITTED','鸟类待专家确认',0),
(7006,401,'V1',301,503,604,4,101,'2026-12-08 09:30:00','北坡针叶林',4,'树冠层活动','油松',30,'IDENTIFIED', 116.352000,40.003000,'MANUAL','3008',3,0,'APPROVED','人工补位点，来源标注为MANUAL',0),
(7007,401,'V1',301,503,604,4,101,'2026-12-08 09:35:00','北坡林地',1,'地面足迹','赤狐',5,'IDENTIFIED', 116.352010,40.003020,'MANUAL',NULL,2,0,'APPROVED','足迹清晰',0),
(7008,401,'V1',301,503,604,4,101,'2026-12-08 09:40:00','北坡灌丛',2,'采食浆果','待鉴定',NULL,'PENDING', 116.352030,40.003010,'MANUAL','3005',2,0,'NEED_FIX','照片模糊，需补正重拍',0),
(7009,401,'V1',301,504,606,4,101,'2026-12-08 10:22:00','南坡落叶林',6,'地面集群取食','喜鹊',9,'IDENTIFIED', 116.351000,39.997000,'GPS_SYSTEM','3006',2,0,'SUBMITTED','选做点复核',0),
(7010,401,'V1',301,505,606,4,101,'2026-12-08 10:21:00','东界林缘',1,'边界巡视','狼',4,'IDENTIFIED', 116.353980,40.000960,'GPS_SYSTEM',NULL,2,1,'APPROVED','东界边界标识完好',0),
(7011,401,'V1',301,505,606,4,101,'2026-12-08 10:25:00','东界灌木',3,'鸣声记录','待鉴定',NULL,'PENDING', 116.353990,40.000950,'GPS_SYSTEM','3003',1,1,'DRAFT','音频待辨识',0),
(7012,401,'V1',301,501,601,4,101,'2026-12-08 08:20:00','林缘',1,'停栖','褐马鸡',12,'IDENTIFIED', 116.345930,39.996130,'GPS_SYSTEM',NULL,2,0,'SUBMITTED','国家一级保护，位置模糊化展示',0),
(7013,401,'V1',301,502,602,4,101,'2026-12-08 08:55:00','溪流',1,'涉水','雁鸭类待鉴定',NULL,'PENDING', 116.348100,39.998940,'GPS_SYSTEM',NULL,1,0,'NEED_FIX','远距离拍摄物种不确定，请专家复核',0),
(7014,401,'V1',301,503,604,4,101,'2026-12-08 09:45:00','北坡',2,'巢区活动','待鉴定',NULL,'PENDING', 116.352020,40.003030,'MANUAL',NULL,1,0,'DRAFT','仅记录未拍到',0),
(7015,401,'V1',301,505,606,4,101,'2026-12-08 10:30:00','东界',4,'树干攀爬','猕猴',8,'IDENTIFIED', 116.353970,40.000970,'GPS_SYSTEM',NULL,2,0,'APPROVED','群体活动',0),
(7016,401,'V1',301,501,601,4,101,'2026-12-08 08:25:00','林缘草地',8,'地面觅食','麻雀',10,'IDENTIFIED', 116.345900,39.996100,'GPS_SYSTEM',NULL,1,1,'APPROVED','常见种',0),
(7017,401,'V1',301,502,602,4,101,'2026-12-08 09:00:00','溪边',1,'静立','苍鹭',NULL,'PENDING', 116.348130,39.998900,'GPS_SYSTEM','3002',1,0,'SUBMITTED','待专家确认',0),
(7018,401,'V1',301,503,604,4,101,'2026-12-08 09:50:00','北坡',1,'蜕皮残迹','待鉴定',NULL,'PENDING', 116.352040,40.003040,'MANUAL',NULL,2,0,'DRAFT','两栖类痕迹',0),
(7019,401,'V1',301,504,606,4,101,'2026-12-08 10:35:00','南坡',3,'枝叶啃食','银杏',29,'IDENTIFIED', 116.351020,39.996990,'GPS_SYSTEM','3001',2,0,'APPROVED','古树群落',0),
(7020,401,'V1',301,505,606,4,101,'2026-12-08 10:38:00','东界',2,'树皮样本','侧柏',31,'IDENTIFIED', 116.353960,40.000980,'GPS_SYSTEM','3009',2,0,'APPROVED','样本已存M4',0),
(7021,403,'V1',3022,508,609,4,101,'2026-12-10 08:18:00','溪谷湿地',5,'水中觅食','荷花',26,'IDENTIFIED', 116.362040,40.007080,'GPS_SYSTEM','3012',2,0,'SUBMITTED','南区湿地复核',0),
(7022,404,'V1',303,511,611,6,102,'2026-12-11 08:15:00','森林',1,'林下活动','梅花鹿',NULL,'PENDING', 116.497060,40.196940,'GPS_SYSTEM',NULL,2,0,'SUBMITTED','B单位独立数据',0)
ON DUPLICATE KEY UPDATE
 `task_id`=VALUES(`task_id`),`task_snapshot_ver`=VALUES(`task_snapshot_ver`),`zone_id`=VALUES(`zone_id`),
 `site_id`=VALUES(`site_id`),`gps_check_id`=VALUES(`gps_check_id`),`executor_id`=VALUES(`executor_id`),`unit_id`=VALUES(`unit_id`),
 `observe_at`=VALUES(`observe_at`),`habitat`=VALUES(`habitat`),`quantity`=VALUES(`quantity`),
 `behavior_desc`=VALUES(`behavior_desc`),`tentative_species`=VALUES(`tentative_species`),`species_id`=VALUES(`species_id`),
 `identify_status`=VALUES(`identify_status`),`lng`=VALUES(`lng`),`lat`=VALUES(`lat`),`source`=VALUES(`source`),
 `media_sample_ids`=VALUES(`media_sample_ids`),`photo_count`=VALUES(`photo_count`),`audio_count`=VALUES(`audio_count`),
 `status`=VALUES(`status`),`remark`=VALUES(`remark`),`is_deleted`=VALUES(`is_deleted`);

-- ----------------------------------------------------------------------------
-- 4. field_drone_sortie：无人机架次（3 条，必做项）
--    任务 402 北区无人机巡查，起降点 116.362000,40.011000
-- ----------------------------------------------------------------------------
INSERT INTO `field_drone_sortie`
(`id`,`task_id`,`zone_id`,`plan_version`,`executor_id`,`unit_id`,`sortie_no`,
 `start_at`,`end_at`,`anomaly_desc`,`summary`,`image_file_ids`,`media_sample_ids`,
 `status`,`is_deleted`)
VALUES
(8001,402,3021,'V1',4,101,'UAV-A02-20261209-01',
 '2026-12-09 08:05:00','2026-12-09 08:42:00',NULL,
 '完成北区规划航线首轮巡查，正射影像已回传，重叠率约75%，未发现异常',
 '103',NULL,'APPROVED',0),
(8002,402,3021,'V1',4,101,'UAV-A02-20261209-02',
 '2026-12-09 09:10:00','2026-12-09 09:35:00','第2架次中途遇阵风，提前返航，北段航线未完成',
 '阵风导致提前返航，北段需补飞，原始影像未覆盖修改',
 '103','3004','NEED_FIX',0),
(8003,402,3021,'V1',4,101,'UAV-A02-20261209-03',
 '2026-12-09 10:00:00','2026-12-09 10:28:00',NULL,
 '补飞北段航线完成，影像与架次01拼接正常，提交验收',
 '103','3004','SUBMITTED',0)
ON DUPLICATE KEY UPDATE
 `task_id`=VALUES(`task_id`),`zone_id`=VALUES(`zone_id`),`plan_version`=VALUES(`plan_version`),
 `executor_id`=VALUES(`executor_id`),`unit_id`=VALUES(`unit_id`),`sortie_no`=VALUES(`sortie_no`),
 `start_at`=VALUES(`start_at`),`end_at`=VALUES(`end_at`),`anomaly_desc`=VALUES(`anomaly_desc`),
 `summary`=VALUES(`summary`),`image_file_ids`=VALUES(`image_file_ids`),`media_sample_ids`=VALUES(`media_sample_ids`),
 `status`=VALUES(`status`),`is_deleted`=VALUES(`is_deleted`);

-- ----------------------------------------------------------------------------
-- 5. field_task_acceptance：成果验收记录（4 条，含退回保留历史）
--    401 地面任务：必到点 501/502/503/505 完成（503 有批准例外）、材料齐全 → 通过
--    402 无人机任务：首次缺第2架次材料 → 需补正；补正后新记录通过，prev 指向旧记录
-- ----------------------------------------------------------------------------
INSERT INTO `field_task_acceptance`
(`id`,`task_id`,`task_snapshot_ver`,`submitter_id`,`reviewer_id`,`unit_id`,
 `status`,`submit_at`,`review_at`,`all_required_sites_done`,`exception_approved`,`material_complete`,
 `opinion`,`prev_acceptance_id`,`is_deleted`)
VALUES
-- 401 地面任务一次通过（503 人工补位已获管理者批准例外）
(9001,401,'V1',4,3,101,'APPROVED',
 '2026-12-08 11:00:00','2026-12-08 14:30:00',1,1,1,
 '必到点501/502/503/505均到达或已批准例外，503人工补位证据完整；观察记录与照片材料齐全，同意通过',
 NULL,0),
-- 402 无人机任务首次提交：架次02标注需补正，材料不齐，退回
(9002,402,'V1',4,3,101,'NEED_FIX',
 '2026-12-09 11:00:00','2026-12-09 15:20:00',1,0,0,
 '架次02因阵风提前返航，北段影像缺失，不满足材料完整性要求，退回补飞后重新提交',
 NULL,0),
-- 402 补正后重新提交并通过，prev_acceptance_id=9002 保留原提交历史
(9003,402,'V1',4,3,101,'APPROVED',
 '2026-12-09 16:00:00','2026-12-09 17:10:00',1,0,1,
 '架次03已补飞北段并与架次01拼接正常，材料齐全，同意通过；历史提交记录保留',
 9002,0),
-- 403 地面复核任务：仍在执行中，未提交验收（必到点未全部完成）
(9004,403,'V1',4,NULL,101,'DRAFT',
 NULL,NULL,0,0,0,
 '南区东界510点尚未走查，待完成后提交',
 NULL,0)
ON DUPLICATE KEY UPDATE
 `task_id`=VALUES(`task_id`),`task_snapshot_ver`=VALUES(`task_snapshot_ver`),
 `submitter_id`=VALUES(`submitter_id`),`reviewer_id`=VALUES(`reviewer_id`),`unit_id`=VALUES(`unit_id`),
 `status`=VALUES(`status`),`submit_at`=VALUES(`submit_at`),`review_at`=VALUES(`review_at`),
 `all_required_sites_done`=VALUES(`all_required_sites_done`),`exception_approved`=VALUES(`exception_approved`),
 `material_complete`=VALUES(`material_complete`),`opinion`=VALUES(`opinion`),
 `prev_acceptance_id`=VALUES(`prev_acceptance_id`),`is_deleted`=VALUES(`is_deleted`);

-- ============================================================================
-- 数据量自检（预期）：
--   field_gps_check_log       12 条（含 ARRIVED / NOT_ARRIVED / LOW_ACCURACY / EXCEPTION / SIMULATED）
--   field_gps_exception_review 1 条（人工补位审批留痕）
--   field_observation         22 条（≥20 ✓，5 种状态，含待鉴定）
--   field_drone_sortie         3 条（APPROVED / NEED_FIX / SUBMITTED）
--   field_task_acceptance      4 条（含退回补正历史链）
-- 验证 SQL：
--   SELECT check_result, COUNT(*) FROM field_gps_check_log GROUP BY check_result;
--   SELECT status, COUNT(*) FROM field_observation GROUP BY status;
--   SELECT COUNT(*) FROM field_observation WHERE species_id IS NULL;  -- 待鉴定
--   SELECT * FROM field_task_acceptance WHERE prev_acceptance_id IS NOT NULL;  -- 补正历史
-- ============================================================================
