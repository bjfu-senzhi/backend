# 认证与账号权限模块（`module/auth/`）

- **归属模块**：M1（组长 / `feature-auth-core`）
- **负责数据表（独享写入）**：`sys_user`、`sys_role`、`sys_user_role`
- **对应 Mapper XML 目录**：`src/main/resources/mapper/auth/`

## 核心职责

- 用户注册、登录校验（密码密文摘要，严禁明文存储）、退出登录（销毁 `HttpSession`）及重置密码。
- 个人基本信息查看与修改；6 类角色权限控制与登录态上下文查询（对外提供 `UserQueryService`）。
- 后台账号查询、启用/禁用、角色授权（**禁止删除、停用或降权最后一个有效超级管理员**；超管不可通过公开注册或修改前端参数获得）。
- **协作约定**：跨模块仅暴露 `UserQueryService` / `AuthContext`，禁止其他模块直接注入本模块 Mapper。
