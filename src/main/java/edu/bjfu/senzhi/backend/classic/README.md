# 传统 Java Web 考核模块包（`classic/`）

- **归属模块**：M9（`feature-overview-classic`）独占维护
- **目录用途**：承载课程设计必考的 `/classic/**` 传统 Java Web 运行入口，配套页面位于 `src/main/webapp/classic/`（当前暂未编写新代码）。

## 规划内容

- 原生 **Servlet**：演示 HTML 表单提交、Cookie 非敏感偏好读写、`HttpSession` 登录会话演示
- **JSP + JavaBean**：支撑至少一组动态列表与编辑页，体现 `request` / `session` / `application` 作用域与 JavaBean 数据传递
- 独立原生 **JDBC** 模块：如个人观察记录查询与新增，使用 `PreparedStatement` 并规范释放连接/语句/结果集资源
