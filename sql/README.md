# 数据库脚本目录（`sql/`）

本目录用于存放 MySQL 8.0 建库、建表及初始化数据脚本。**所有脚本与本地配置的数据库密码统一设为 `123456`**。

## 脚本清单

- [00_create_db.sql](00_create_db.sql)（M1 维护）：已就绪，创建 `senzhi_db`（`utf8mb4`）。
- [01_schema.sql](01_schema.sql)（M1 汇总冻结）：当前已包含 **M1 核心 5 张表**（`sys_user`、`sys_role`、`sys_user_role`、`sys_file`、`sys_file_relation`）；后续 M2–M9 业务表评审定稿后按外键依赖顺序接入。
- [m5_community_notification.sql](m5_community_notification.sql)（M5）：社区帖子、评论、点赞、举报、审核记录与站内通知 6 张表，评审后由 M1 并入汇总 DDL。
- `data/`（M1–M9 分模块维护）：各业务模块的初始化测试数据脚本，详见 [data/README.md](data/README.md)。当前已就绪 M1 脚本：[data/01_auth_seed.sql](data/01_auth_seed.sql)。

## 本地初始化执行方式（MySQL 8.0，密码 `123456`）

```powershell
mysql -u root -p123456 --default-character-set=utf8mb4 < sql/00_create_db.sql
mysql -u root -p123456 --default-character-set=utf8mb4 senzhi_db < sql/01_schema.sql
mysql -u root -p123456 --default-character-set=utf8mb4 senzhi_db < sql/data/01_auth_seed.sql
```
