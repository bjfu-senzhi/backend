# AOP 操作审计日志与系统接口配置模块（`module/audit/`）

- **归属模块**：M9（`feature-overview-classic`）
- **负责数据表（独享写入）**：`sys_operation_log`、`sys_biz_history`、`sys_api_config`
- **对应 Mapper XML 目录**：`src/main/resources/mapper/audit/`

## 核心职责

- **Spring AOP（`@Aspect`）审计切面**：定义 `@AuditLog` 注解与全局日志切面，自动记录关键写操作、批量删除（成功/失败数量及原因）、跨单位操作及实际操作者/执行身份；**严禁记录明文密码、API 密钥或完整敏感坐标**。
- **业务状态流转历史**：提供 `BizHistoryService` 记录并按时间、用户、业务类型查询状态流转历史与审计日志（支持列表分页与受控归档/移出默认视图）。
- **外部接口与模拟参数配置**：供管理员配置识图/知音/知道的外部接口或模拟模式参数；**外部 API Key 与敏感口令严禁返回前端或输出到日志**。
- **协作约定**：全组通过 `@AuditLog` 与 `BizHistoryService` 接入，禁止其他模块直接注入本模块 Mapper。
