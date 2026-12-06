-- 与 08_field_exec_schema.sql 配套。只追加本次例外处理的审计依据。
USE senzhi_db;
CREATE TABLE IF NOT EXISTS field_gps_exception_review (
    gps_check_id BIGINT UNSIGNED NOT NULL PRIMARY KEY,
    reviewer_id BIGINT UNSIGNED NOT NULL,
    decision VARCHAR(16) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    reviewed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_field_exception_gps FOREIGN KEY (gps_check_id) REFERENCES field_gps_check_log(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
