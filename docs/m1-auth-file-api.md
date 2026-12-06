# M1 认证与公共文件接口契约

> **同步状态：已同步至 Apifox（2026-12-05）。**
> Apifox 项目：`森知平台API`（项目 ID `9108143`，主分支 `main`），目录「M1 认证与文件」（folderId `100971886`），
> 共 21 个接口，状态均为 `developing`（已实现、待联调）。
> 本文件由 M1（`feature-auth-core`）维护，路由或字段变更须先更新 Apifox 再改代码。

## 1. 通用约定

- 统一响应结构：`{ "code": 200, "message": "OK", "data": ... }`
- HTTP 状态码与业务 `code` 同步，便于前端统一处理。
- 分页结构：`{ records, total, page, pageSize, totalPages }`。
- 批量删除回执：`{ successCount, failCount, failures: [{ id, name, reason }] }`。
- 鉴权：`HttpSession` + `HandlerInterceptor`；未登录 `401`，无权限 `403`。
- 所有接口 UTF-8 JSON；时间字段为 ISO-8601（`yyyy-MM-dd HH:mm:ss`）。

| code | 含义 |
| :--- | :--- |
| 200 | 成功 |
| 400 | 请求参数错误（含密码策略、口令错误、密保答案错误） |
| 401 | 未登录 / 会话已过期 / 用户名或密码错误 |
| 403 | 已登录但无权限（含账号被禁用） |
| 404 | 目标资源不存在 |
| 409 | 业务状态冲突（用户名/邮箱重复、最后超管保护、文件被引用） |
| 500 | 服务器内部异常 |

## 2. 认证接口（`/api/auth`）

### 2.1 注册 `POST /api/auth/register`（公开）

请求体：

| 字段 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| username | String | 是 | 4-64 位，仅字母/数字/下划线，全局唯一 |
| password | String | 是 | 8-64 位，必须同时含字母与数字 |
| realName | String | 是 | ≤64 |
| email | String | 否 | 合法邮箱，非空时全局唯一 |
| phone | String | 否 | ≤32 |
| securityQuestion | String | 否 | ≤128 |
| securityAnswer | String | 否 | ≤128，仅存 PBKDF2 摘要 |

响应 `data`：新用户 ID（Long）。

约束：注册**只能**获得 `USER` 角色，任何参数都无法获得 `SUPER_ADMIN` / `SYS_ADMIN`。

失败：`409` 用户名或邮箱已存在；`400` 密码不满足策略。

### 2.2 登录 `POST /api/auth/login`（公开）

请求：`{ "username": "...", "password": "..." }`

响应 `data`：当前用户对象（见 2.4）。

行为：

- 口令校验失败与账号不存在均返回 `401`「用户名或密码错误」（不区分，避免账号枚举）。
- 账号被禁用返回 `403`「账号已被禁用，请联系管理员」。
- 登录成功会**先作废旧会话再新建会话**（防会话固定），并更新 `last_login_at`。

### 2.3 登出 `POST /api/auth/logout`（登录）

销毁 `HttpSession`，返回 `200`。

### 2.4 当前用户 `GET /api/auth/me`（登录）

响应 `data`：

```json
{
  "id": 9,
  "username": "user_demo",
  "realName": "林小知（普通用户）",
  "email": "user_demo@senzhi.edu.cn",
  "phone": "13800000009",
  "avatarFileId": 1,
  "status": 1,
  "lastLoginAt": "2026-12-05 20:10:00",
  "roles": ["USER"],
  "superAdmin": false
}
```

**不返回** `passwordHash` 与 `securityAnswerHash`。

### 2.5 修改资料 `PUT /api/auth/me`（登录）

请求：`{ realName, email, phone, avatarFileId }`。邮箱与他人重复返回 `409`。

### 2.6 修改密码 `PUT /api/auth/password`（登录）

请求：`{ "oldPassword": "...", "newPassword": "..." }`

失败：`400` 原密码不正确 / 新密码与原密码相同 / 不满足密码策略。
成功后当前会话失效，需重新登录。

### 2.7 查询密保问题 `GET /api/auth/security-question?username=xxx`（公开）

响应 `data`：`{ "username": "...", "securityQuestion": "您就读的院校名称是？" }`

失败：`404` 账号不存在或已禁用（不泄露账号状态）；`409` 未设置密保问题。

### 2.8 密保重置密码 `POST /api/auth/password/reset`（公开）

请求：`{ "username": "...", "securityAnswer": "...", "newPassword": "..." }`

失败：`404` 账号不存在；`403` 账号禁用；`409` 未设置密保；`400` 答案错误或密码策略不符。

## 3. 后台账号管理（`/api/admin`，仅 `SYS_ADMIN` / `SUPER_ADMIN`）

| 方法 | 路径 | 说明 |
| :--- | :--- | :--- |
| GET | `/api/admin/users` | 分页查询，参数 `page`、`pageSize`、`username`、`realName`、`status`、`roleCode`；请求页超范围时自动回退到最后一页 |
| GET | `/api/admin/users/{id}` | 详情（含角色列表） |
| PUT | `/api/admin/users/{id}/status` | `{ "status": 0|1 }`，禁用最后超管返回 `409` |
| PUT | `/api/admin/users/{id}/roles` | `{ "roleIds": [1,6] }` 覆盖式授权；非超管变更超管角色返回 `403`；移除最后超管角色返回 `409` |
| POST | `/api/admin/users/batch-delete` | `{ "ids": [...], "reason": "..." }`，逐条返回失败原因 |
| GET | `/api/admin/roles` | 角色字典（6 类） |

批量删除规则：

- 不能删除当前登录账号（该条进入 `failures`）。
- 不能删除最后一个有效超管（该条进入 `failures`，其余继续执行）。
- 同一批次内若删除掉其中一个超管，后续判定基于实时剩余集合，不会一次清空全部超管。

**最后超管保护**：`有效超管 = is_deleted=0 AND status=1 AND 拥有 SUPER_ADMIN 角色`。
任何会使有效超管数降为 0 的操作返回 `409`，并在事务内以 `SELECT ... FOR UPDATE` 串行化。

## 4. 公共文件（`/api/files`）

| 方法 | 路径 | 权限 | 说明 |
| :--- | :--- | :--- | :--- |
| POST | `/api/files/upload` | 登录 | `multipart/form-data`：`file`（必填）、`accessScope`（PUBLIC/ORG/PRIVATE，默认 PRIVATE）、`orgId` |
| GET | `/api/files/{id}` | 按 accessScope | 元数据 |
| GET | `/api/files/{id}/download` | 按 accessScope | 下载（`attachment`） |
| GET | `/api/files/{id}/preview` | 按 accessScope | 预览（`inline`） |
| DELETE | `/api/files/{id}` | 上传者/管理员 | 逻辑删除 |
| POST | `/api/files/{fileId}/relations` | 登录 | `{ bizType, bizId, sortOrder }` |
| GET | `/api/files?bizType=&bizId=` | 登录 | 按业务对象查询（按 `sortOrder` 升序） |

### 4.1 上传约束

- 扩展名白名单：`jpg/jpeg/png/gif/webp/wav/mp3/pdf/doc/docx/xls/xlsx`
- 单文件上限 **20MB**（`web.xml` 与 Service 双重限制）
- MIME 必须与介质类型一致（图片 `image/*`、音频 `audio/*`、文档 `application/*`），
  拒绝 `text/*`、HTML、JavaScript 与可执行文件
- 服务端使用 **UUID 重命名**，绝不拼接原始文件名；计算 SHA-256
- 落库失败时自动清理已写入磁盘的文件

### 4.2 访问控制

| accessScope | 可读对象 |
| :--- | :--- |
| `PUBLIC` | 任何人（含未登录游客） |
| `ORG` | 同单位成员（M7 提供 `org_member` 前仅管理员可读） |
| `PRIVATE` | 上传者本人、`SUPER_ADMIN`、`SYS_ADMIN` |

越权返回 `403`；不存在或已删除返回 `404`。
下载响应设置 `Content-Disposition` 与 `X-Content-Type-Options: nosniff`。

### 4.3 删除与关联

- 文件被业务对象引用时删除返回 `409`，`message` 中列出引用方（如 `SPECIES#100`）。
- 同一 `bizType + bizId + fileId` 重复绑定为幂等操作，仅更新排序号。

## 5. 待对齐事项

1. ~~上述 21 条路由需在 Apifox 中创建并确认~~ → 已于 2026-12-05 通过 `apifox-cli` 创建于
   「M1 认证与文件」目录（folderId `100971886`），状态 `developing`；前端可据此 Mock。
2. `ORG` 级别文件的单位成员判定依赖 M7 的 `org_member`，当前 `LoginUser.orgIds` 恒为空集合。
3. 密比重置密码无法跨会话强制下线（无会话注册表），当前仅保证“下次受保护请求需有效登录态”。
