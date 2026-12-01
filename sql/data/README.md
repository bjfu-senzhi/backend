# 分模块初始化数据脚本目录（`sql/data/`）

为避免 9 人同时修改同一份数据脚本引发 Git 冲突，各模块初始化测试数据拆分为独立文件维护（当前仅搭建目录说明，暂未生成 SQL 文件）。

## 脚本命名与课设硬性数据指标

| 文件名 | 责任模块 | 必须达到的初始化数据指标 |
| :--- | :--- | :--- |
| `01_auth_seed.sql` | M1 (`feature-auth-core`) | 覆盖 6 类角色的可演示账号（超级管理员、系统管理员、双单位管理者/作业员、专家、普通用户）及基础文件记录 |
| `02_species_seed.sql` | M2 (`feature-species`) | **≥30 条物种**（动、植物各 ≥10），动、植物各至少 1 条完整至“种”的分类路径 |
| `03_kg_qa_seed.sql` | M3 (`feature-kg-qa`) | **≥20 条知识关系**、**≥20 组问答样例**（覆盖物种认识、影像采集、观察记录、平台操作 4 主题） |
| `04_identify_sample_seed.sql` | M4 (`feature-identify-sample`) | 4 类识图及知音测试样例；**≥60 条物种样本**（图像、音频各 ≥20，覆盖 ≥10 个物种且含待鉴定样本） |
| `05_community_notify_seed.sql` | M5 (`feature-community-notify`) | **≥10 篇多状态社区帖子**（草稿/待审核/已发布/退回修改/已下架）、评论/点赞/举报及站内通知样例 |
| `06_expert_seed.sql` | M6 (`feature-expert`) | **≥10 个多状态专家问题**、专家认证资料及识别/观察复核记录 |
| `07_org_area_plan_seed.sql` | M7 (`feature-org-area-plan`) | **≥2 个测试单位**、**≥3 个有边界作业区**（其中 1 个含 ≥2 个分区）、**≥4 项任务**（地面/无人机各 ≥1）、**≥12 个计划点** |
| `08_field_exec_seed.sql` | M8 (`feature-field-exec`) | **≥20 条观察记录**、地面 GPS 到达核验与人工补位例外记录、无人机架次与成果验收记录 |
| `09_audit_seed.sql` | M9 (`feature-overview-classic`) | 审计操作日志、业务状态流转历史与系统接口配置初始数据 |
