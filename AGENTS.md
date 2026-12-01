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

## 2. 前后端分离与 Apifox 接口契约

- `/api/**` 仅对外提供 JSON 接口，**所有路由、入参、出参及状态枚举须与团队 Apifox 文档保持一致**；修改接口前须同步更新 Apifox（及导出契约）。
- 统一响应结构（如 `{ code, message, data }`）、统一服务端分页结构与统一批量删除回执（返回 `successCount`、`failCount` 及失败明细原因）。
- 鉴权采用 **`HttpSession` + Spring MVC `HandlerInterceptor`**：未登录返回 `401`，无权限返回 `403`；登出须销毁 Session。
- 严格落实 **6 类角色权限**（游客、注册用户、专家、作业人员、单位管理者、系统/超级管理员）与**单位间数据隔离**；禁止删除、停用或降权最后一个有效超级管理员。

## 3. 业务与安全规范

- **删除策略**：涉及物种、分类、任务、样本、单位、用户等有历史关联的数据，**禁止物理级联删除**；必须逻辑删除或拒绝并返回原因。
- **智能能力封装**：识图、知音、知道问答均由 Java 服务层统一封装（支持 OpenAI 兼容 HTTP 接口 + 可复现的本地规则/模拟兜底）。模拟接口**必须返回模拟标识**，禁止伪造不存在的参考文献。
- **安全红线**：密码严禁明文存储；外部 API Key 与数据库口令严禁返回前端或输出到日志；文件上传须校验扩展名/大小并做安全重命名。
- **地理坐标**：统一采用 **WGS84 十进制度（保留 6 位小数）**。

## 4. Git 分支与协作规范

- **禁止在 `main` 分支直接修改开发**（仅仓库初始化由维护者提交基座）。
- 开发新功能前先同步最新 `main`，切出个人/模块分支：`feature-{个人或模块标识}`（建议与 `frontend` 同模块分支名保持一致）。
- 本地确认编译通过（`./mvnw test-compile` 或 `mvn compile`）并通过 Apifox 自测后，再提交 Pull Request（PR）合并至 `main`。
- 若 PR 出现分支冲突，请与对应冲突代码修改人协商解决，禁止直接覆盖他人改动。
- 严禁提交 `target/`、`*.iml` 等本地构建或个人 IDE 文件。
