-- ============================================================================
-- 森知平台 M7：单位、调查项目、作业区/分区、任务与计划点建表脚本
-- 归属模块：M7 / feature-org-area-plan
-- 适用环境：MySQL 8.0+ | InnoDB | utf8mb4
--
-- 说明：
--   1. 本脚本只创建 M7 独享写入的 6 张表。
--   2. user_id / leader_id / executor_id 与 M1 的 sys_user 为逻辑关联，不建跨模块外键。
--   3. 经纬度统一为 WGS84 十进制度 DECIMAL(9,6)。
--   4. 有历史任务/成果的数据只做停用或逻辑删除，禁止级联物理删除。
-- ============================================================================
USE `senzhi_db`;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `org_organization` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '单位ID',
    `name`        VARCHAR(100) NOT NULL COMMENT '单位名称',
    `code`        VARCHAR(50)  NOT NULL COMMENT '单位编码',
    `intro`       VARCHAR(500) NULL COMMENT '单位简介',
    `status`      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/INACTIVE',
    `is_deleted`  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_org_code` (`code`),
    KEY `idx_org_status` (`status`, `is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='M7 单位';

CREATE TABLE IF NOT EXISTS `org_member` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '成员关系ID',
    `org_id`      BIGINT UNSIGNED NOT NULL COMMENT '单位ID',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '用户ID，逻辑关联 sys_user.id（M1）',
    `duty`        VARCHAR(50)  NOT NULL DEFAULT 'WORKER' COMMENT '职责：MANAGER/WORKER/EXPERT',
    `status`      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/INACTIVE',
    `is_deleted`  TINYINT(1)   NOT NULL DEFAULT 0,
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_org_member` (`org_id`, `user_id`),
    KEY `idx_member_user` (`user_id`, `status`, `is_deleted`),
    CONSTRAINT `fk_member_org` FOREIGN KEY (`org_id`) REFERENCES `org_organization` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='M7 单位成员';

CREATE TABLE IF NOT EXISTS `field_project` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '项目ID',
    `org_id`      BIGINT UNSIGNED NOT NULL COMMENT '所属单位ID',
    `name`        VARCHAR(200) NOT NULL COMMENT '项目名称',
    `leader_id`   BIGINT UNSIGNED NULL COMMENT '项目负责人用户ID，逻辑关联 sys_user.id（M1）',
    `start_at`    DATE NULL COMMENT '项目开始日期',
    `end_at`      DATE NULL COMMENT '项目结束日期',
    `description` VARCHAR(1000) NULL COMMENT '项目说明',
    `status`      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/ARCHIVED',
    `is_deleted`  TINYINT(1)   NOT NULL DEFAULT 0,
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_project_org` (`org_id`, `status`, `is_deleted`),
    CONSTRAINT `fk_project_org` FOREIGN KEY (`org_id`) REFERENCES `org_organization` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='M7 调查项目';

CREATE TABLE IF NOT EXISTS `field_work_area` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '作业区/分区ID',
    `org_id`        BIGINT UNSIGNED NOT NULL COMMENT '所属单位ID',
    `project_id`    BIGINT UNSIGNED NOT NULL COMMENT '所属项目ID',
    `parent_id`     BIGINT UNSIGNED NULL COMMENT '父作业区ID；分区填写父作业区ID',
    `area_no`       VARCHAR(50)  NULL COMMENT '作业区/分区编号',
    `name`          VARCHAR(200) NOT NULL COMMENT '作业区/分区名称',
    `area_type`     VARCHAR(16)  NOT NULL DEFAULT 'POLYGON' COMMENT 'RECT/POLYGON/CIRCLE',
    `center_lng`    DECIMAL(9,6) NULL COMMENT '中心经度 WGS84',
    `center_lat`    DECIMAL(9,6) NULL COMMENT '中心纬度 WGS84',
    `radius_m`      DECIMAL(10,2) NULL COMMENT '圆形半径（米）',
    `boundary_json` JSON NULL COMMENT '边界 GeoJSON；矩形/多边形保存闭合顶点',
    `leader_id`     BIGINT UNSIGNED NULL COMMENT '区域负责人用户ID，逻辑关联 sys_user.id（M1）',
    `habitat`       VARCHAR(300) NULL COMMENT '主要生境',
    `focus_species` VARCHAR(500) NULL COMMENT '重点动植物',
    `admin_region`  VARCHAR(200) NULL COMMENT '行政区划',
    `description`   VARCHAR(1000) NULL COMMENT '区域说明',
    `version`       INT NOT NULL DEFAULT 1 COMMENT '边界版本号',
    `status`        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/INACTIVE',
    `is_deleted`    TINYINT(1) NOT NULL DEFAULT 0,
    `created_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_area_project` (`project_id`, `is_deleted`),
    KEY `idx_area_org` (`org_id`, `is_deleted`),
    KEY `idx_area_parent` (`parent_id`),
    CONSTRAINT `fk_area_org` FOREIGN KEY (`org_id`) REFERENCES `org_organization` (`id`),
    CONSTRAINT `fk_area_project` FOREIGN KEY (`project_id`) REFERENCES `field_project` (`id`),
    CONSTRAINT `fk_area_parent` FOREIGN KEY (`parent_id`) REFERENCES `field_work_area` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='M7 作业区与二级分区';

CREATE TABLE IF NOT EXISTS `field_task` (
    `id`                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '任务ID',
    `task_no`            VARCHAR(50)  NOT NULL COMMENT '任务编号',
    `project_id`         BIGINT UNSIGNED NOT NULL COMMENT '项目ID',
    `org_id`             BIGINT UNSIGNED NOT NULL COMMENT '所属单位ID',
    `work_area_id`       BIGINT UNSIGNED NOT NULL COMMENT '作业区ID',
    `zone_id`            BIGINT UNSIGNED NULL COMMENT '分区ID；空表示整个作业区',
    `name`               VARCHAR(200) NOT NULL COMMENT '任务名称',
    `execution_type`     VARCHAR(16)  NOT NULL DEFAULT 'GROUND' COMMENT 'GROUND/UAV',
    `target_species`     VARCHAR(300) NULL COMMENT '目标物种，或“待鉴定”',
    `objective`          VARCHAR(1000) NULL COMMENT '调查目标',
    `priority`           VARCHAR(16)  NOT NULL DEFAULT 'NORMAL' COMMENT 'LOW/NORMAL/HIGH/URGENT',
    `leader_id`          BIGINT UNSIGNED NULL COMMENT '任务负责人用户ID',
    `executor_id`        BIGINT UNSIGNED NULL COMMENT '执行人员用户ID',
    `start_at`           DATETIME NULL COMMENT '计划开始时间',
    `end_at`             DATETIME NULL COMMENT '计划结束时间',
    `material_requirement` VARCHAR(1000) NULL COMMENT '材料要求',
    `task_boundary_json` JSON NULL COMMENT '任务执行范围 GeoJSON；空表示继承作业区/分区边界',
    `survey_area_json`   JSON NULL COMMENT '无人机普查区域 GeoJSON',
    `takeoff_lng`        DECIMAL(9,6) NULL COMMENT '无人机起降点经度 WGS84',
    `takeoff_lat`        DECIMAL(9,6) NULL COMMENT '无人机起降点纬度 WGS84',
    `planned_route_json` JSON NULL COMMENT '无人机计划样线 GeoJSON',
    `image_requirement`  VARCHAR(1000) NULL COMMENT '无人机影像要求',
    `status`             VARCHAR(32) NOT NULL DEFAULT 'DRAFT' COMMENT '任务状态',
    `snapshot_version`   VARCHAR(32) NULL COMMENT '发布计划版本号',
    `plan_json`          JSON NULL COMMENT '发布时锁定的完整计划快照',
    `published_by`       BIGINT UNSIGNED NULL COMMENT '发布人用户ID',
    `published_at`       DATETIME NULL COMMENT '发布时间',
    `cancel_reason`      VARCHAR(500) NULL COMMENT '取消原因',
    `is_deleted`         TINYINT(1) NOT NULL DEFAULT 0,
    `created_at`         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_task_no` (`org_id`, `task_no`),
    KEY `idx_task_project` (`project_id`, `is_deleted`),
    KEY `idx_task_org` (`org_id`, `is_deleted`),
    KEY `idx_task_area` (`work_area_id`, `zone_id`),
    KEY `idx_task_executor` (`executor_id`, `status`),
    CONSTRAINT `fk_task_project` FOREIGN KEY (`project_id`) REFERENCES `field_project` (`id`),
    CONSTRAINT `fk_task_org` FOREIGN KEY (`org_id`) REFERENCES `org_organization` (`id`),
    CONSTRAINT `fk_task_area` FOREIGN KEY (`work_area_id`) REFERENCES `field_work_area` (`id`),
    CONSTRAINT `fk_task_zone` FOREIGN KEY (`zone_id`) REFERENCES `field_work_area` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='M7 野外任务';

CREATE TABLE IF NOT EXISTS `field_survey_site` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '计划点/样线ID',
    `task_id`        BIGINT UNSIGNED NOT NULL COMMENT '任务ID',
    `seq_no`         INT NOT NULL COMMENT '走查顺序',
    `name`           VARCHAR(100) NOT NULL COMMENT '计划点名称',
    `site_type`      VARCHAR(16) NOT NULL DEFAULT 'POINT' COMMENT 'POINT/LINE',
    `lng`            DECIMAL(9,6) NULL COMMENT '点位经度 WGS84',
    `lat`            DECIMAL(9,6) NULL COMMENT '点位纬度 WGS84',
    `line_json`      JSON NULL COMMENT '样线 GeoJSON LineString',
    `required_flag`  TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否必到',
    `radius_m`       DECIMAL(10,2) NOT NULL DEFAULT 50 COMMENT '到达半径 30-300 米',
    `min_photo_count` INT NOT NULL DEFAULT 0 COMMENT '最低照片数 0-20',
    `habitat`        VARCHAR(300) NULL COMMENT '点位生境说明',
    `description`    VARCHAR(500) NULL COMMENT '点位作业说明',
    `is_deleted`     TINYINT(1) NOT NULL DEFAULT 0,
    `created_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_site_task_seq` (`task_id`, `seq_no`),
    CONSTRAINT `fk_site_task` FOREIGN KEY (`task_id`) REFERENCES `field_task` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='M7 任务计划点与样线';
