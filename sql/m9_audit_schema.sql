-- M9 独立建表脚本（提交 M1 审核后汇总，不修改 01_schema.sql）。
-- 不清空、不重建已有表。仅在确认目标数据库后执行。
USE senzhi_db;
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS sys_operation_log (
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
 user_id BIGINT UNSIGNED NULL COMMENT '实际操作者ID，未登录或后台任务可空',
 role_code VARCHAR(32) NULL COMMENT '明确的执行角色，无法确定时为空',
 biz_type VARCHAR(64) NOT NULL,
 biz_id BIGINT UNSIGNED NULL,
 operation VARCHAR(64) NOT NULL,
 source_org_id BIGINT UNSIGNED NULL,
 target_org_id BIGINT UNSIGNED NULL,
 cross_org TINYINT(1) NULL COMMENT '未知时NULL，已知时0或1',
 result VARCHAR(16) NOT NULL COMMENT 'SUCCESS/PARTIAL/FAILURE',
 success_count INT UNSIGNED NULL,
 fail_count INT UNSIGNED NULL,
 error_code VARCHAR(64) NULL COMMENT '受控错误代码，不记录异常原文',
 failure_details TEXT NULL COMMENT '失败对象ID及受控原因代码',
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 is_deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '1归档，非物理删除',
 archived_by BIGINT UNSIGNED NULL,
 archived_at DATETIME NULL,
 PRIMARY KEY (id),
 KEY idx_m9_log_time (is_deleted,created_at,id),
 KEY idx_m9_log_user (user_id,created_at),
 KEY idx_m9_log_biz (biz_type,biz_id,created_at),
 KEY idx_m9_log_org (target_org_id,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS sys_biz_history (
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
 biz_type VARCHAR(64) NOT NULL,
 biz_id BIGINT UNSIGNED NOT NULL,
 old_status VARCHAR(64) NULL,
 new_status VARCHAR(64) NOT NULL,
 user_id BIGINT UNSIGNED NOT NULL,
 role_code VARCHAR(32) NOT NULL,
 source_org_id BIGINT UNSIGNED NULL,
 target_org_id BIGINT UNSIGNED NULL,
 reason VARCHAR(64) NOT NULL COMMENT '受控原因代码，原始业务意见由业务模块保存',
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 is_deleted TINYINT(1) NOT NULL DEFAULT 0,
 archived_by BIGINT UNSIGNED NULL,
 archived_at DATETIME NULL,
 PRIMARY KEY (id),
 KEY idx_m9_history_time (is_deleted,created_at,id),
 KEY idx_m9_history_user (user_id,created_at),
 KEY idx_m9_history_biz (biz_type,biz_id,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
-- API 配置预留结构；密钥加密及调用对接在下一阶段实现。
CREATE TABLE IF NOT EXISTS sys_api_config (
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
 api_name VARCHAR(100) NOT NULL,
 api_type VARCHAR(32) NOT NULL COMMENT '识图/知音/知道类型编码待联调确认',
 api_url VARCHAR(512) NULL,
 model_name VARCHAR(100) NULL,
 api_key_encrypted TEXT NULL COMMENT '仅存密文，不得存明文',
 call_mode VARCHAR(16) NOT NULL DEFAULT 'MOCK',
 enabled TINYINT(1) NOT NULL DEFAULT 0,
 timeout_ms INT UNSIGNED NOT NULL DEFAULT 10000,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 updated_by BIGINT UNSIGNED NULL,
 is_deleted TINYINT(1) NOT NULL DEFAULT 0,
 PRIMARY KEY (id),
 KEY idx_m9_config_type (api_type,is_deleted,enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
