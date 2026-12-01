# 全局配置与拦截器包（`config/`）

- **归属模块**：M1（组长 / `feature-auth-core`）冻结维护
- **目录用途**：存放 Spring MVC 与 Web 层全局基础设施配置（当前暂未编写 Java 代码）。

## 规划内容

- Spring MVC 全局配置（JSON 序列化、静态资源、CORS/编码等）
- `AuthInterceptor`（基于 `HttpSession` + `HandlerInterceptor` 实现登录态校验、未登录返回 `401`、无权限返回 `403` 及单位间数据隔离上下文注入）
- `GlobalExceptionHandler`（`@ControllerAdvice` 统一异常处理与参数校验错误输出）
