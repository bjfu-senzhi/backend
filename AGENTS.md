# AGENT Instructions — 森知平台后端（backend）

本仓库为北京林业大学《Java Web 技术》课程设计——**森知野生动植物识别与知识服务平台** 后端仓库（`edu.bjfu.senzhi.backend`）。

## 1. 核心架构与考核红线

- **主体架构（经典 SSM）**：使用 **Spring 5.x + Spring MVC 5.x + MyBatis 3.x**，Maven 打包为 `war`，部署于 **Tomcat 9.x**（Java EE 8 / `javax.servlet.*`，编译目标与 `pom.xml` 保持一致）。
  - **禁止**仅依赖 Spring Boot 实现主体功能。
  - **禁止**引入 Jakarta EE 9+（`jakarta.servlet.*`），以免与 Tomcat 9 冲突。
- **必考传统 Java Web 模块（必须保留可运行入口）**：
  - 在 `/classic/**` 下保留原生 **Servlet**（表单提交、Cookie 偏好、`HttpSession` 会话演示）、**JSP + JavaBean**（至少一组动态列表与编辑页，体现 `request` / `session` / `application` 作用域）以及独立的**原生 JDBC** 模块（`PreparedStatement` 且规范释放资源）。
- **Spring 核心能力落地**：
  - 使用 IoC 管理 Bean；使用 **Spring AOP（`@Aspect`）** 自动记录关键业务操作日志；多表写入、批量删除与任务快照使用 **`@Transactional`** 声明式事务；通过 `@ControllerAdvice` 实现统一异常处理。
- **数据库约定**：
  - 使用 MySQL 8.0，**所有脚本与配置的数据库密码统一设为 `123456`**。
  - 公共数据库脚本统一存放在 `sql/`，接口契约与协作文档存放在 `docs/`。

## 2. 目录结构、模块分工与隔离规范

修改任意目录或业务模块前，请先阅读仓库总览 [README.md](README.md) 及对应子目录的 `README.md`，确认表归属与职责边界。

### 公共与基座目录索引

- 仓库总览：[README.md](README.md)
- 数据库脚本：[sql/README.md](sql/README.md) | 分模块种子数据：[sql/data/README.md](sql/data/README.md)
- 接口契约与验收清单：[docs/README.md](docs/README.md)
- 公共基础包（M1）：[common/README.md](src/main/java/edu/bjfu/senzhi/backend/common/README.md)
- 全局配置与拦截器（M1）：[config/README.md](src/main/java/edu/bjfu/senzhi/backend/config/README.md)
- Spring / MyBatis 配置（M1）：[resources/spring/README.md](src/main/resources/spring/README.md)
- MyBatis XML 总目录：[resources/mapper/README.md](src/main/resources/mapper/README.md)
- 业务模块总规范：[module/README.md](src/main/java/edu/bjfu/senzhi/backend/module/README.md)
- 传统 Java Web 考核模块（M9）：[classic/README.md](src/main/java/edu/bjfu/senzhi/backend/classic/README.md) | JSP 页面：[webapp/classic/README.md](src/main/webapp/classic/README.md)

### 9 人业务模块索引

| 模块 | 负责人（GitHub / 微信名） | 推荐分支 | 业务包说明（Java 模块 README） | Mapper XML 目录 | 独享写入表 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **M1** | Aokolic | `feature-auth-core` | [auth](src/main/java/edu/bjfu/senzhi/backend/module/auth/README.md)、[file](src/main/java/edu/bjfu/senzhi/backend/module/file/README.md) | [auth](src/main/resources/mapper/auth/README.md)、[file](src/main/resources/mapper/file/README.md) | `sys_user`, `sys_role`, `sys_user_role`, `sys_file`, `sys_file_relation` |
| **M2** | 胡洪瑞 | `feature-species` | [species](src/main/java/edu/bjfu/senzhi/backend/module/species/README.md) | [species](src/main/resources/mapper/species/README.md) | `bio_taxon`, `bio_species`, `bio_species_favorite`, `bio_species_revision` |
| **M3** | 待认领 | `feature-kg-qa` | [knowledge](src/main/java/edu/bjfu/senzhi/backend/module/knowledge/README.md)、[qa](src/main/java/edu/bjfu/senzhi/backend/module/qa/README.md) | [knowledge](src/main/resources/mapper/knowledge/README.md)、[qa](src/main/resources/mapper/qa/README.md) | `kg_entity`, `kg_relation`, `qa_chat_session`, `qa_chat_message`, `qa_answer_reference` |
| **M4** | SunMohan2006 | `feature-identify-sample` | [identify](src/main/java/edu/bjfu/senzhi/backend/module/identify/README.md)、[sample](src/main/java/edu/bjfu/senzhi/backend/module/sample/README.md) | [identify](src/main/resources/mapper/identify/README.md)、[sample](src/main/resources/mapper/sample/README.md) | `ai_identify_task`, `ai_identify_result`, `bio_species_sample` |
| **M5** | YORKTOWN3 | `feature-community-notify` | [community](src/main/java/edu/bjfu/senzhi/backend/module/community/README.md)、[notification](src/main/java/edu/bjfu/senzhi/backend/module/notification/README.md) | [community](src/main/resources/mapper/community/README.md)、[notification](src/main/resources/mapper/notification/README.md) | `cms_post`, `cms_comment`, `cms_post_like`, `cms_report`, `cms_content_review`, `sys_notification` |
| **M6** |  yinanjang737-eng  | `feature-expert` | [expert](src/main/java/edu/bjfu/senzhi/backend/module/expert/README.md) | [expert](src/main/resources/mapper/expert/README.md) | `exp_profile`, `exp_question`, `exp_reply`, `biz_verification` |
| **M7** | ChinaDavidson | `feature-org-area-plan` | [org](src/main/java/edu/bjfu/senzhi/backend/module/org/README.md)、[workarea](src/main/java/edu/bjfu/senzhi/backend/module/workarea/README.md)、[taskplan](src/main/java/edu/bjfu/senzhi/backend/module/taskplan/README.md) | [org](src/main/resources/mapper/org/README.md)、[workarea](src/main/resources/mapper/workarea/README.md)、[taskplan](src/main/resources/mapper/taskplan/README.md) | `org_organization`, `org_member`, `field_project`, `field_work_area`, `field_task`, `field_survey_site` |
| **M8** | dqadsg（丁淇安，GPS 核验与现场采集） / Kaka0124（李海波，验收业务与统计导出） | `feature-field-exec-dingqian` / `feature-field-exec-lihaibo` | [fieldexec](src/main/java/edu/bjfu/senzhi/backend/module/fieldexec/README.md)、[export](src/main/java/edu/bjfu/senzhi/backend/module/export/README.md) | [fieldexec](src/main/resources/mapper/fieldexec/README.md)、[export](src/main/resources/mapper/export/README.md) | `field_observation`, `field_gps_check_log`, `field_drone_sortie`, `field_task_acceptance` |
| **M9** | sata-nnn（铁逸凡） | `feature-overview-classic` | [overview](src/main/java/edu/bjfu/senzhi/backend/module/overview/README.md)、[audit](src/main/java/edu/bjfu/senzhi/backend/module/audit/README.md)、[classic](src/main/java/edu/bjfu/senzhi/backend/classic/README.md) | [overview](src/main/resources/mapper/overview/README.md)、[audit](src/main/resources/mapper/audit/README.md) | `sys_operation_log`, `sys_biz_history`, `sys_api_config` |

### 模块隔离红线

- 业务子包统一按 `controller/`、`service/`、`mapper/`、`entity/`、`dto/`、`vo/` 分层。
- **禁止跨模块直接注入对方的 Mapper**；跨模块调用须通过公共 Service 接口（如 `UserQueryService`、`FileService`、`NotificationService`、`SpeciesReadService`、`SampleWriteService`、`ExpertQuestionCreateService`）或 `@AuditLog` 注解。
- 仅修改本模块包、`src/main/resources/mapper/<模块>/` 与 `sql/data/` 下对应种子脚本；改动 `pom.xml`、`common/`、`config/`、`resources/spring/`、`sql/01_schema.sql` 等公共基座前须先与 M1（组长）对齐。

## 3. 前后端分离与 Apifox 接口契约

- Apifox 项目：`森知平台API`（项目 ID：`9108143`，默认主分支：`main`，本地默认配置见 `.apifox/settings.json`；严禁将个人 API 访问令牌写入仓库）。
- `/api/**` 仅对外提供 JSON 接口，**所有路由、入参、出参及状态枚举须与团队 Apifox 文档保持一致**；修改接口前须同步更新 Apifox（及导出契约）。
- 统一响应结构（如 `{ code, message, data }`）、统一服务端分页结构与统一批量删除回执（返回 `successCount`、`failCount` 及失败明细原因）。
- 鉴权采用 **`HttpSession` + Spring MVC `HandlerInterceptor`**：未登录返回 `401`，无权限返回 `403`；登出须销毁 Session。
- 严格落实 **6 类角色权限**（游客、注册用户、专家、作业人员、单位管理者、系统/超级管理员）与**单位间数据隔离**；禁止删除、停用或降权最后一个有效超级管理员。

## 4. 业务与安全规范

- **删除策略**：涉及物种、分类、任务、样本、单位、用户等有历史关联的数据，**禁止物理级联删除**；必须逻辑删除或拒绝并返回原因。
- **统计口径**：物种数、样本数、观察数与作业区数按有效 ID 严格去重计数，一份媒体附件只对应一条样本记录，逻辑删除数据默认不计入有效统计。
- **智能能力封装**：识图、知音、知道问答均由 Java 服务层统一封装（支持 OpenAI 兼容 HTTP 接口 + 可复现的本地规则/模拟兜底）。模拟接口**必须返回模拟标识**，禁止伪造不存在的参考文献。
- **安全红线**：密码严禁明文存储；外部 API Key 与数据库口令严禁返回前端或输出到日志；文件上传须校验扩展名/大小并做安全重命名。
- **地理坐标**：统一采用 **WGS84 十进制度（保留 6 位小数）**。

## 5. Git 分支与协作规范

- **禁止在 `main` 分支直接修改开发**（仅仓库初始化由维护者提交基座）。
- 开发新功能前先同步最新 `main`，切出个人/模块分支：`feature-{个人或模块标识}`（建议与 `frontend` 同模块分支名保持一致）。
- 本地确认编译通过（`./mvnw test-compile` 或 `mvn compile`）并通过 Apifox 自测后，再提交 Pull Request（PR）合并至 `main`。
- 若 PR 出现分支冲突，请与对应冲突代码修改人协商解决，禁止直接覆盖他人改动。
- 严禁提交 `target/`、`*.iml` 等本地构建或个人 IDE 文件。
