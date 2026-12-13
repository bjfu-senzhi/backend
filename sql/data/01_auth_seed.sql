-- ============================================================================
-- 森知野生动植物识别与知识服务平台 — M1 角色与演示账号初始化数据
-- 责任模块：M1 (feature-auth-core)
-- 涵盖数据：
--   1. 6 类系统角色（含 5 类登录角色 + 超级管理员）
--   2. 10 个固定 ID 演示账号（覆盖超管、系统管理员、双单位管理者/作业员、双方向专家、普通用户、M5 管理员）
--   3. 用户角色关联与 2 条公共示例文件记录
--
-- 演示账号统一登录口令：Senzhi@123
--   - password_hash 算法：PBKDF2-SHA256（65536 次迭代，256 位输出）
--   - 格式：pbkdf2_sha256$65536$<saltHex>$<hashHex>
-- 演示账号密保问题：您就读的院校名称是？ | 密保答案：北京林业大学
-- ============================================================================

USE `senzhi_db`;
SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. 初始化 6 类角色（游客为未登录状态，不建数据库账号，仅表内体现全部授权角色）
-- ----------------------------------------------------------------------------
INSERT INTO `sys_role` (`id`, `role_code`, `role_name`, `is_super_admin`, `data_scope`, `description`, `status`)
VALUES
    (1, 'SUPER_ADMIN',  '超级管理员',   1, 'ALL',      '拥有全系统全部业务与超级管理员授权管理权限，禁止删除/停用/降权最后一个有效超管', 1),
    (2, 'SYS_ADMIN',    '系统管理员',   0, 'PLATFORM', '负责账号与普通角色授权、内容审核、基础资料、接口配置与系统日志查询', 1),
    (3, 'ORG_ADMIN',    '单位管理者',   0, 'ORG',      '负责本单位成员、调查项目、作业区/分区边界、任务发布与成果验收导出', 1),
    (4, 'FIELD_WORKER', '作业人员',     0, 'ASSIGNED', '负责接收本单位分派任务，开展移动端GPS到达核验、现场观察采集与无人机架次记录', 1),
    (5, 'EXPERT',       '认证专家',     0, 'ASSIGNED', '经审核授权后处理分派给本人的鉴定复核与专家问答，参与物种知识共建', 1),
    (6, 'USER',         '注册用户',     0, 'SELF',     '管理本人的识别任务、物种收藏、观察记录、社区分享与专家提问', 1)
ON DUPLICATE KEY UPDATE
    `role_name`      = VALUES(`role_name`),
    `is_super_admin` = VALUES(`is_super_admin`),
    `data_scope`     = VALUES(`data_scope`),
    `description`    = VALUES(`description`),
    `status`         = VALUES(`status`);

-- ----------------------------------------------------------------------------
-- 2. 初始化 9 个固定 ID 演示用户（满足 6 类角色 + 双测试单位隔离演练）
--    默认登录密码：Senzhi@123 | 密保答案：北京林业大学
-- ----------------------------------------------------------------------------
INSERT INTO `sys_user` (
    `id`, `username`, `password_hash`, `real_name`, `email`, `phone`,
    `avatar_file_id`, `security_question`, `security_answer_hash`, `status`, `is_deleted`
)
VALUES
    (1, 'superadmin',     'pbkdf2_sha256$65536$a1b2c3d4e5f60718293a4b5c6d7e8f90$98962e1f60291c65a1c441161c05d6bce80c9269a5232fccc9016ef4618e5ac7', '张林（超管）',     'superadmin@senzhi.edu.cn',     '13800000001', 1, '您就读的院校名称是？', 'pbkdf2_sha256$65536$102030405060708090a0b0c0d0e0f001$b4e22ce9565965984d2a69697c7263d59d9d9fd39181e578c9231dc1b64e8c40', 1, 0),
    (2, 'sysadmin',       'pbkdf2_sha256$65536$a1b2c3d4e5f60718293a4b5c6d7e8f90$98962e1f60291c65a1c441161c05d6bce80c9269a5232fccc9016ef4618e5ac7', '李木（系统管理员）', 'sysadmin@senzhi.edu.cn',       '13800000002', 1, '您就读的院校名称是？', 'pbkdf2_sha256$65536$102030405060708090a0b0c0d0e0f001$b4e22ce9565965984d2a69697c7263d59d9d9fd39181e578c9231dc1b64e8c40', 1, 0),
    (3, 'orgadmin_a',     'pbkdf2_sha256$65536$a1b2c3d4e5f60718293a4b5c6d7e8f90$98962e1f60291c65a1c441161c05d6bce80c9269a5232fccc9016ef4618e5ac7', '王松（A单位管理）',  'orgadmin_a@senzhi.edu.cn',     '13800000003', 1, '您就读的院校名称是？', 'pbkdf2_sha256$65536$102030405060708090a0b0c0d0e0f001$b4e22ce9565965984d2a69697c7263d59d9d9fd39181e578c9231dc1b64e8c40', 1, 0),
    (4, 'worker_a',       'pbkdf2_sha256$65536$a1b2c3d4e5f60718293a4b5c6d7e8f90$98962e1f60291c65a1c441161c05d6bce80c9269a5232fccc9016ef4618e5ac7', '赵柏（A单位作业）',  'worker_a@senzhi.edu.cn',       '13800000004', 1, '您就读的院校名称是？', 'pbkdf2_sha256$65536$102030405060708090a0b0c0d0e0f001$b4e22ce9565965984d2a69697c7263d59d9d9fd39181e578c9231dc1b64e8c40', 1, 0),
    (5, 'orgadmin_b',     'pbkdf2_sha256$65536$a1b2c3d4e5f60718293a4b5c6d7e8f90$98962e1f60291c65a1c441161c05d6bce80c9269a5232fccc9016ef4618e5ac7', '陈桦（B单位管理）',  'orgadmin_b@senzhi.edu.cn',     '13800000005', 1, '您就读的院校名称是？', 'pbkdf2_sha256$65536$102030405060708090a0b0c0d0e0f001$b4e22ce9565965984d2a69697c7263d59d9d9fd39181e578c9231dc1b64e8c40', 1, 0),
    (6, 'worker_b',       'pbkdf2_sha256$65536$a1b2c3d4e5f60718293a4b5c6d7e8f90$98962e1f60291c65a1c441161c05d6bce80c9269a5232fccc9016ef4618e5ac7', '周杨（B单位作业）',  'worker_b@senzhi.edu.cn',       '13800000006', 1, '您就读的院校名称是？', 'pbkdf2_sha256$65536$102030405060708090a0b0c0d0e0f001$b4e22ce9565965984d2a69697c7263d59d9d9fd39181e578c9231dc1b64e8c40', 1, 0),
    (7, 'expert_botany',  'pbkdf2_sha256$65536$a1b2c3d4e5f60718293a4b5c6d7e8f90$98962e1f60291c65a1c441161c05d6bce80c9269a5232fccc9016ef4618e5ac7', '刘银杏（植物专家）', 'expert_botany@senzhi.edu.cn',  '13800000007', 1, '您就读的院校名称是？', 'pbkdf2_sha256$65536$102030405060708090a0b0c0d0e0f001$b4e22ce9565965984d2a69697c7263d59d9d9fd39181e578c9231dc1b64e8c40', 1, 0),
    (8, 'expert_zoology', 'pbkdf2_sha256$65536$a1b2c3d4e5f60718293a4b5c6d7e8f90$98962e1f60291c65a1c441161c05d6bce80c9269a5232fccc9016ef4618e5ac7', '孙苍鹭（动物专家）', 'expert_zoology@senzhi.edu.cn', '13800000008', 1, '您就读的院校名称是？', 'pbkdf2_sha256$65536$102030405060708090a0b0c0d0e0f001$b4e22ce9565965984d2a69697c7263d59d9d9fd39181e578c9231dc1b64e8c40', 1, 0),
    (9, 'user_demo',      'pbkdf2_sha256$65536$a1b2c3d4e5f60718293a4b5c6d7e8f90$98962e1f60291c65a1c441161c05d6bce80c9269a5232fccc9016ef4618e5ac7', '林小知（普通用户）', 'user_demo@senzhi.edu.cn',      '13800000009', 1, '您就读的院校名称是？', 'pbkdf2_sha256$65536$102030405060708090a0b0c0d0e0f001$b4e22ce9565965984d2a69697c7263d59d9d9fd39181e578c9231dc1b64e8c40', 1, 0),
    (10, 'aa',             'pbkdf2_sha256$65536$909257fbab01a9d0eb698ade8ce1113a$81328ae08afceb2edadda57463b8042b20fb67ec3fde206f49e77baf5a5e7b65', '金大武（M5管理员）', 'aa@senzhi.edu.cn',           '13800000010', 1, '您就读的院校名称是？', 'pbkdf2_sha256$65536$b288044b179ec0dcd7281bc005ba1b34$c63f2ca374013bc6ee95ac4ba1f69b92356948a512d93da9a3b1def9e9dc5cc5', 1, 0)
ON DUPLICATE KEY UPDATE
    `real_name`            = VALUES(`real_name`),
    `email`                = VALUES(`email`),
    `phone`                = VALUES(`phone`),
    `security_question`    = VALUES(`security_question`),
    `security_answer_hash` = VALUES(`security_answer_hash`),
    `status`               = VALUES(`status`),
    `is_deleted`           = VALUES(`is_deleted`);

-- ----------------------------------------------------------------------------
-- 3. 绑定用户与角色关系
-- ----------------------------------------------------------------------------
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `granted_by`, `remark`)
VALUES
    (1, 1, 1, 1, '初始化超级管理员账号'),
    (2, 2, 2, 1, '初始化系统管理员账号'),
    (3, 3, 3, 1, '初始化测试单位A管理者'),
    (4, 4, 4, 3, '初始化测试单位A作业人员'),
    (5, 5, 3, 1, '初始化测试单位B管理者'),
    (6, 6, 4, 5, '初始化测试单位B作业人员'),
    (7, 7, 5, 2, '初始化植物学方向认证专家'),
    (8, 8, 5, 2, '初始化动物学方向认证专家'),
    (9, 9, 6, 9, '初始化注册用户演示账号'),
    (10, 10, 2, 1, '初始化M5系统管理员账号')
ON DUPLICATE KEY UPDATE
    `granted_by` = VALUES(`granted_by`),
    `remark`     = VALUES(`remark`);

-- ----------------------------------------------------------------------------
-- 4. 初始化公共基础文件记录与关联（供头像及文件接口联调）
-- ----------------------------------------------------------------------------
INSERT INTO `sys_file` (
    `id`, `original_name`, `stored_name`, `storage_path`, `file_ext`, `mime_type`,
    `media_category`, `file_size`, `sha256_hash`, `access_scope`, `org_id`, `uploader_id`, `is_deleted`
)
VALUES
    (1, 'default_avatar.png', 'seed_default_avatar_001.png', '/uploads/public/seed_default_avatar_001.png', 'png', 'image/png',       'IMAGE', 12480, NULL, 'PUBLIC', NULL, 1, 0),
    (2, 'field_guide_v1.pdf', 'seed_field_guide_002.pdf',    '/uploads/public/seed_field_guide_002.pdf',    'pdf', 'application/pdf', 'DOC',   85620, NULL, 'PUBLIC', NULL, 2, 0)
ON DUPLICATE KEY UPDATE
    `original_name`  = VALUES(`original_name`),
    `storage_path`   = VALUES(`storage_path`),
    `access_scope`   = VALUES(`access_scope`),
    `is_deleted`     = VALUES(`is_deleted`);

INSERT INTO `sys_file_relation` (`id`, `biz_type`, `biz_id`, `file_id`, `sort_order`, `created_by`)
VALUES
    (1, 'USER_AVATAR', 1, 1, 1, 1)
ON DUPLICATE KEY UPDATE
    `sort_order` = VALUES(`sort_order`);
