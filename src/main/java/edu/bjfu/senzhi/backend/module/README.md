# 9 人垂直业务模块总目录（`module/`）

本目录按功能模块划分 17 个业务子包，由 **M1–M9** 各自认领维护（当前仅建立目录结构与说明，暂未生成代码）。

## 分层与协作规范

- **推荐子包结构**：每个业务模块内部统一按 `controller/`、`service/`、`mapper/`、`entity/`、`dto/`、`vo/` 组织。
- **表归属隔离**：每个模块只对自身负责的数据表执行写操作；多表写入、批量删除与状态快照必须使用 `@Transactional`。
- **跨模块调用红线**：**禁止跨模块直接注入对方的 Mapper**，跨模块协作一律通过对方暴露的公共 Service 接口完成（如 `UserQueryService`、`FileService`、`NotificationService`、`SpeciesReadService`、`SampleWriteService`、`ExpertQuestionCreateService`、`@AuditLog`）。
