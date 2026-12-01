# 森知野生动植物识别与知识服务平台 — 后端仓库（`backend`）

北京林业大学《Java Web 技术》课程设计后端工程（`edu.bjfu.senzhi.backend`）。

## 1. 技术栈与架构概览

- **主体架构**：经典 SSM（Spring 5.x + Spring MVC 5.x + MyBatis 3.x），Maven 打包为 `war`，部署于 Tomcat 9.x（Java EE 8 / `javax.servlet.*`）。
- **传统 Java Web 考核模块**：保留 `/classic/**` 原生 Servlet、JSP + JavaBean 与独立原生 JDBC 示例模块。
- **数据库**：MySQL 8.0（本地开发及提交脚本数据库密码统一设为 `123456`）。
- **前后端协作**：`/api/**` 提供统一 JSON 接口，以团队 Apifox 文档为唯一接口契约。

## 2. 目录结构说明

| 目录 | 用途 | 维护责任 |
| :--- | :--- | :--- |
| `sql/` | 建库脚本、全库 DDL 与分模块初始化数据脚本 | M1 汇总 DDL，各模块自维 `sql/data/` |
| `docs/` | 接口契约、全系统列表验收清单等协作文档 | M1 牵头，全员共同维护 |
| `src/main/java/edu/bjfu/senzhi/backend/common/` | 统一响应、分页、批量删除回执、异常与公共枚举 | M1 冻结维护 |
| `src/main/java/edu/bjfu/senzhi/backend/config/` | SSM 全局配置、Session 权限拦截器、全局异常处理 | M1 冻结维护 |
| `src/main/java/edu/bjfu/senzhi/backend/classic/` | `/classic/**` 原生 Servlet、JavaBean 与原生 JDBC | M9 独占维护 |
| `src/main/java/edu/bjfu/senzhi/backend/module/` | 9 人垂直业务模块代码（按模块隔离） | M1–M9 按模块各自维护 |
| `src/main/resources/spring/` | Spring / Spring MVC / MyBatis 整合配置文件 | M1 冻结维护 |
| `src/main/resources/mapper/` | 按业务模块拆分的 MyBatis `*Mapper.xml` 映射文件 | M1–M9 按模块各自维护 |
| `src/main/webapp/classic/` | `/classic/**` 配套 JSP 动态列表与编辑页面 | M9 独占维护 |

## 3. 9 人垂直模块分工映射表

| 编号 | 成员分支名 | 负责模块 | 后端包路径 (`module.*`) | 负责数据表（独享写入） |
| :--- | :--- | :--- | :--- | :--- |
| **M1** | `feature-auth-core` | SSM 基座、账号权限、公共文件服务 | `auth`、`file`（及 `common`、`config`） | `sys_user`、`sys_role`、`sys_user_role`、`sys_file`、`sys_file_relation` |
| **M2** | `feature-species` | 7 级生物分类树、物种图鉴、收藏与资料修订 | `species` | `bio_taxon`、`bio_species`、`bio_species_favorite`、`bio_species_revision` |
| **M3** | `feature-kg-qa` | 知识关系图谱、知道智能问答（溯源与转专家） | `knowledge`、`qa` | `kg_entity`、`kg_relation`、`qa_chat_session`、`qa_chat_message`、`qa_answer_reference` |
| **M4** | `feature-identify-sample` | 识图（4 类）、知音声音辨识、物种样本中心 | `identify`、`sample` | `ai_identify_task`、`ai_identify_result`、`bio_species_sample` |
| **M5** | `feature-community-notify` | 社区交流分享、内容审核与举报、站内通知中心 | `community`、`notification` | `cms_post`、`cms_comment`、`cms_post_like`、`cms_report`、`cms_content_review`、`sys_notification` |
| **M6** | `feature-expert` | 专家认证管理、专家问答工作台、识别/观察专家复核 | `expert` | `exp_profile`、`exp_question`、`exp_reply`、`biz_verification` |
| **M7** | `feature-org-area-plan` | 单位与项目隔离、作业区/分区边界、任务发布分派 | `org`、`workarea`、`taskplan` | `org_organization`、`org_member`、`field_project`、`field_work_area`、`field_task`、`field_survey_site` |
| **M8** | `feature-field-exec` | 地面走查 GPS 核验、现场采集、无人机架次、验收导出 | `fieldexec`、`export` | `field_observation`、`field_gps_check_log`、`field_drone_sortie`、`field_task_acceptance` |
| **M9** | `feature-overview-classic` | 超管全局概览、AOP 日志与接口配置、`/classic/**` | `overview`、`audit`（及 `classic`） | `sys_operation_log`、`sys_biz_history`、`sys_api_config` |
