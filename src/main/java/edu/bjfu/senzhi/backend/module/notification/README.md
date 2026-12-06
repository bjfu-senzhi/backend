# 全局站内通知中心模块（`module/notification/`）

- **归属模块**：M5（`feature-community-notify`）
- **负责数据表（独享写入）**：`sys_notification`
- **对应 Mapper XML 目录**：`src/main/resources/mapper/notification/`

## 当前实现

- 未读数、通知分页、类型/已读筛选；
- 单条与批量标记已读；
- 单条与批量逻辑删除；
- 对其他模块提供统一的 `NotificationService.send(...)` 公共接口。

## 核心职责

- 站内通知收发与状态管理：支持未读/已读状态查询、单条/批量标记已读、按业务类型筛选及受控批量删除。
- **全局协作服务**：对外提供 `NotificationService` 接口，供社区审核退回（M5）、专家任务分派/补充材料/答复（M6）、野外任务分派/验收退回（M7/M8）等模块统一发送真实站内通知。
- **协作约定**：其他模块只能调用 `NotificationService`，禁止直接注入本模块 Mapper。
