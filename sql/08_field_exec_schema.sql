-- ============================================================================
-- 森知平台 — M8 现场执行模块建表脚本（DDL）
-- 归属模块：M8 / feature-field-exec
-- 适用环境：MySQL 8.0+ | InnoDB | utf8mb4
--
-- 说明：
--   1. 本脚本为 M8 独享写入的 4 张表，遵守全组公共建表约定。
--   2. 因 M7（field_task / field_survey_site 等）尚未建表，本模块暂不建立
--      物理外键，改用逻辑关联字段 + 注释，待 M7 表就绪后再由 M1 统一补外键。
--   3. 本脚本由 M8 自行维护，不修改组长冻结的 01_schema.sql。
--      待评审通过后，由 M1 汇总进总脚本。
--   4. 关键业务红线（任务书 7(2)/7(6)）：
--      - 坐标统一 WGS84 十进制度，DECIMAL(9,6)，保留 6 位小数。
--      - 原始实测值与人工修正值分别保存。
--      - 人工补位不得标记为 GPS 实测、不得自动判定到达成功。
--      - 位置来源至少区分：GPS/系统定位、地图选点、手工输入、测试模拟。
-- ============================================================================

USE `senzhi_db`;
SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. field_gps_check_log：GPS 到达核验日志（M8 独享写入）
--    记录每一次定位核验，原始值与修正值分开存，人工补位单独标记。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `field_gps_check_log` (
    `id`                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `task_id`             BIGINT UNSIGNED NOT NULL COMMENT '任务ID（逻辑关联 field_task.id，M7）',
    `site_id`             BIGINT UNSIGNED NULL     COMMENT '计划走查点ID（逻辑关联 field_survey_site.id，M7）',
    `executor_id`         BIGINT UNSIGNED NOT NULL COMMENT '执行人ID（逻辑关联 sys_user.id，M1）',
    `unit_id`             BIGINT UNSIGNED NULL     COMMENT '所属单位ID（单位数据隔离用，逻辑关联 org_organization.id，M7）',

    -- 原始实测值（来自设备 GPS / 系统定位，不可被覆盖）
    `measure_lng`         DECIMAL(9,6)    NULL     COMMENT '原始实测经度 WGS84（-180~180，6位小数）',
    `measure_lat`         DECIMAL(9,6)    NULL     COMMENT '原始实测纬度 WGS84（-90~90，6位小数）',
    `accuracy_meters`     DECIMAL(10,2)   NULL     COMMENT '定位精度（米），用于判断是否满足任务精度要求',
    `locate_time`         DATETIME        NULL     COMMENT '定位时间（由设备返回，非服务器时间）',
    `coordinate_system`   VARCHAR(16)     NOT NULL DEFAULT 'WGS84' COMMENT '坐标系，统一 WGS84；其他坐标系须转换后入库',

    -- 位置来源：GPS/系统定位、地图选点、手工输入、测试模拟
    `source`              VARCHAR(32)     NOT NULL COMMENT '位置来源：GPS_SYSTEM/MAP_PICK/MANUAL/SIMULATED',
    `is_gps_actual`       TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否 GPS 实测：仅 GPS_SYSTEM 且未人工补位时为 1；补位一律 0',

    -- 人工修正值（补位/地图选点），与原始值分开保存
    `corrected_lng`       DECIMAL(9,6)    NULL     COMMENT '人工修正后经度 WGS84（补位时填写）',
    `corrected_lat`       DECIMAL(9,6)    NULL     COMMENT '人工修正后纬度 WGS84（补位时填写）',
    `is_manual_override`  TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否人工补位：1是（须填原因），0否',
    `override_reason`     VARCHAR(500)    NULL     COMMENT '补位原因（权限拒绝/超时/精度不足等），补位时必填',

    -- 核验结果
    `radius_meters`       DECIMAL(10,2)   NULL     COMMENT '该点到达半径（米），30~300，来自任务快照',
    `distance_meters`     DECIMAL(10,2)   NULL     COMMENT '实测位置到计划点距离（米），由服务端计算',
    `in_range`            TINYINT(1)      NULL     COMMENT '是否在到达半径内：1是，0否；人工补位不得仅凭修正值置 1',
    `check_result`        VARCHAR(32)     NOT NULL DEFAULT 'PENDING' COMMENT '核验结果：PENDING/ARRIVED/NOT_ARRIVED/LOW_ACCURACY/EXCEPTION',
    `exception_status`    VARCHAR(32)     NULL     COMMENT '例外处理状态：NONE/PENDING/APPROVED/REJECTED',

    `is_deleted`          TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
    `created_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_gps_task_site` (`task_id`, `site_id`),
    KEY `idx_gps_executor` (`executor_id`),
    KEY `idx_gps_result` (`check_result`),
    KEY `idx_gps_unit` (`unit_id`, `is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='M8 GPS到达核验日志（原始实测值与人工修正值分开保存）';

-- ----------------------------------------------------------------------------
-- 2. field_observation：现场观察记录（M8 独享写入）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `field_observation` (
    `id`                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `task_id`             BIGINT UNSIGNED NOT NULL COMMENT '任务ID（逻辑关联 field_task.id，M7）',
    `task_snapshot_ver`   VARCHAR(32)     NULL     COMMENT '任务快照版本号（现场执行引用发布时快照）',
    `zone_id`             BIGINT UNSIGNED NULL     COMMENT '分区ID（逻辑关联 field_work_area.id，M7）',
    `site_id`             BIGINT UNSIGNED NULL     COMMENT '计划走查点ID（逻辑关联 field_survey_site.id，M7）',
    `gps_check_id`        BIGINT UNSIGNED NULL     COMMENT '关联的GPS核验记录ID（逻辑关联 field_gps_check_log.id）',
    `executor_id`         BIGINT UNSIGNED NOT NULL COMMENT '记录人ID（逻辑关联 sys_user.id，M1）',
    `unit_id`             BIGINT UNSIGNED NULL     COMMENT '所属单位ID（单位数据隔离用）',

    -- 观察内容
    `observe_at`          DATETIME        NOT NULL COMMENT '观察时间',
    `habitat`             VARCHAR(200)    NULL     COMMENT '生境描述',
    `quantity`            INT UNSIGNED    NULL     COMMENT '观察到数量',
    `behavior_desc`       VARCHAR(500)    NULL     COMMENT '行为说明',
    `tentative_species`   VARCHAR(200)    NULL     COMMENT '暂定物种名；不确定时填"待鉴定"，禁止为完成任务强填',
    `species_id`          BIGINT UNSIGNED NULL     COMMENT '确定物种ID（逻辑关联 bio_species.id，M2；待鉴定时为空）',
    `identify_status`     VARCHAR(32)     NOT NULL DEFAULT 'PENDING' COMMENT '鉴定状态：PENDING待鉴定/IDENTIFIED已确定',

    -- 现场位置（引用核验记录中的有效值，同样区分来源）
    `lng`                 DECIMAL(9,6)    NULL     COMMENT '现场经度 WGS84（6位小数）',
    `lat`                 DECIMAL(9,6)    NULL     COMMENT '现场纬度 WGS84（6位小数）',
    `source`              VARCHAR(32)     NOT NULL DEFAULT 'GPS_SYSTEM' COMMENT '位置来源：GPS_SYSTEM/MAP_PICK/MANUAL/SIMULATED',

    -- 媒体样本（经 M4 SampleWriteService 入库防重复计数，此处仅存逻辑关联）
    `media_sample_ids`    VARCHAR(500)    NULL     COMMENT '关联的媒体样本ID列表（逗号分隔，逻辑关联 bio_species_sample.id，M4）',
    `photo_count`         INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '照片数量（任务可要求 0~20 张）',
    `audio_count`         INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '音频数量',

    `status`              VARCHAR(32)     NOT NULL DEFAULT 'DRAFT' COMMENT '记录状态：DRAFT草稿/SUBMITTED已提交/NEED_FIX需补正/APPROVED已通过',
    `remark`              VARCHAR(500)    NULL     COMMENT '备注/异常说明',
    `is_deleted`          TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
    `created_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_obs_task_site` (`task_id`, `site_id`),
    KEY `idx_obs_gps_check` (`gps_check_id`),
    KEY `idx_obs_executor` (`executor_id`),
    KEY `idx_obs_status` (`status`),
    KEY `idx_obs_unit` (`unit_id`, `is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='M8 现场观察记录';

-- ----------------------------------------------------------------------------
-- 3. field_drone_sortie：无人机巡查架次记录（M8 独享写入，加分项）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `field_drone_sortie` (
    `id`                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `task_id`             BIGINT UNSIGNED NOT NULL COMMENT '任务ID（逻辑关联 field_task.id，M7）',
    `zone_id`             BIGINT UNSIGNED NULL     COMMENT '分区ID（逻辑关联 field_work_area.id，M7）',
    `plan_version`        VARCHAR(32)     NULL     COMMENT '计划版本号（发布时锁定）',
    `executor_id`         BIGINT UNSIGNED NOT NULL COMMENT '执行人ID（逻辑关联 sys_user.id，M1）',
    `unit_id`             BIGINT UNSIGNED NULL     COMMENT '所属单位ID（单位数据隔离用）',

    `sortie_no`           VARCHAR(64)     NOT NULL COMMENT '架次编号',
    `start_at`            DATETIME        NULL     COMMENT '开始时间',
    `end_at`              DATETIME        NULL     COMMENT '结束时间',
    `anomaly_desc`        VARCHAR(500)    NULL     COMMENT '现场异常说明',
    `summary`             VARCHAR(1000)   NULL     COMMENT '现场总结',
    `image_file_ids`      VARCHAR(500)    NULL     COMMENT '原始影像文件ID列表（逻辑关联 sys_file.id，M1；不覆盖原图）',
    `media_sample_ids`    VARCHAR(500)    NULL     COMMENT '关联样本ID列表（知图计数/识别结果，逻辑关联 M4）',

    `status`              VARCHAR(32)     NOT NULL DEFAULT 'DRAFT' COMMENT '架次状态：DRAFT/SUBMITTED/NEED_FIX/APPROVED',
    `is_deleted`          TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
    `created_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sortie_task_no` (`task_id`, `sortie_no`),
    KEY `idx_sortie_executor` (`executor_id`),
    KEY `idx_sortie_unit` (`unit_id`, `is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='M8 无人机巡查架次记录（加分项）';

-- ----------------------------------------------------------------------------
-- 4. field_task_acceptance：成果验收记录（M8 独享写入）
--    提交验收前：全部必到点须完成，或已有管理者批准的例外结论。
--    退回需保留原提交历史，此处以新版本记录 + 状态流转实现。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `field_task_acceptance` (
    `id`                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `task_id`             BIGINT UNSIGNED NOT NULL COMMENT '任务ID（逻辑关联 field_task.id，M7）',
    `task_snapshot_ver`   VARCHAR(32)     NULL     COMMENT '验收所依据的任务快照版本号',
    `submitter_id`        BIGINT UNSIGNED NOT NULL COMMENT '提交人ID（逻辑关联 sys_user.id，M1）',
    `reviewer_id`         BIGINT UNSIGNED NULL     COMMENT '验收人ID（管理者，逻辑关联 sys_user.id，M1）',
    `unit_id`             BIGINT UNSIGNED NULL     COMMENT '所属单位ID（单位数据隔离用）',

    `status`              VARCHAR(32)     NOT NULL DEFAULT 'DRAFT' COMMENT '验收状态：DRAFT/SUBMITTED/NEED_FIX需补正/APPROVED已通过/REJECTED',
    `submit_at`           DATETIME        NULL     COMMENT '提交时间',
    `review_at`           DATETIME        NULL     COMMENT '验收时间',

    -- 完整性核验（提交前由服务端校验，全部满足才允许提交）
    `all_required_sites_done` TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '全部必到点是否完成：1是，0否',
    `exception_approved`      TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '是否已有管理者批准的例外结论：1是，0否',
    `material_complete`       TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '材料（照片/音频/影像）是否齐全：1是，0否',

    `opinion`             VARCHAR(1000)   NULL     COMMENT '验收意见；退回时须填写具体意见',
    `prev_acceptance_id`  BIGINT UNSIGNED NULL     COMMENT '上一次验收记录ID（逻辑关联本表，保留提交历史）',
    `is_deleted`          TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
    `created_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_acc_task` (`task_id`),
    KEY `idx_acc_status` (`status`),
    KEY `idx_acc_unit` (`unit_id`, `is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='M8 成果验收记录（提交前校验必到点与材料完整性）';
