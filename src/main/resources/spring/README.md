# Spring / MyBatis 整合配置目录（`resources/spring/`）

- **归属模块**：M1（组长 / `feature-auth-core`）冻结维护
- **目录用途**：存放经典 SSM 框架核心配置文件（当前暂未生成 XML 配置文件）。

## 规划内容

- `applicationContext.xml`（Spring IoC、数据源与 Druid/HikariCP 连接池、MyBatis `SqlSessionFactoryBean`、扫描 `module/**/mapper`、声明式事务管理器与 `@Aspect` 自动代理）
- `spring-mvc.xml`（扫描 Controller、`HandlerInterceptor` 注册、Jackson 消息转换器与文件上传解析器）
- `mybatis-config.xml`（MyBatis 全局配置与分页插件配置）
