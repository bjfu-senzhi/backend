-- 仅供 M9 本地课堂演示；提交全库 DDL 前须经 M1 确认。
-- 依赖 M1 sys_user 表；不修改 M8 field_observation 或公共 DDL。
USE senzhi_db;
CREATE TABLE IF NOT EXISTS classic_observation_demo (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  species_name VARCHAR(100) NOT NULL,
  note VARCHAR(500) NOT NULL DEFAULT '',
  is_deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY(id), KEY idx_classic_user_deleted(user_id,is_deleted,id),
  CONSTRAINT fk_classic_demo_user FOREIGN KEY(user_id) REFERENCES sys_user(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='独立经典 JDBC 教学演示，不计入正式业务统计';
