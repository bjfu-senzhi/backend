# M7 单位、项目、作业区与任务计划 API

> **Apifox 同步状态：已同步（2026-12-06）。**
> 项目：`森知平台API`（项目 ID `9108143`，主分支 `main`）。
> 目录：「M7 单位作业区与任务计划」（folderId `100971893`），下设
> 「单位与成员」`101260361`、「调查项目」`101260362`、「作业区与分区」`101260363`、
> 「任务与计划」`101260364`，共 30 个接口，状态均为 `developing`。
> 本文件与 Apifox 冲突时，先以团队评审确认结果同步更新两边，禁止只改一侧。
> 所有接口返回 `{code,message,data}`；写操作由 `ORG_ADMIN`、`SYS_ADMIN`、
> `SUPER_ADMIN` 执行，服务端再次校验单位归属与成员关系。经纬度统一为 WGS84
> 十进制度，保留 6 位小数。

## 权限与数据范围

- `SUPER_ADMIN`、`SYS_ADMIN`：全平台单位/项目/作业区/任务范围。
- `ORG_ADMIN`：只能维护 `org_member.duty = MANAGER` 且状态有效的本单位数据。
- `FIELD_WORKER`：任务列表与详情只能读取 `executor_id = 当前用户` 的任务。
- 其他已登录成员：可以读取有效成员关系所属单位的单位、项目和作业区，但不能写入。
- 所有删除均采用逻辑删除或拒绝删除；有历史任务/成果的区域不允许直接删除。

## 单位与成员

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/field/orgs` | 单位分页：`page`、`pageSize`、`keyword`、`status` |
| POST | `/api/field/orgs` | 新建单位，仅系统管理员/超管 |
| GET | `/api/field/orgs/{id}` | 单位详情 |
| PUT | `/api/field/orgs/{id}` | 修改单位，仅系统管理员/超管 |
| DELETE | `/api/field/orgs/{id}` | 逻辑停用；有项目时拒绝 |
| POST | `/api/field/orgs/batch-delete` | 批量停用，返回成功/失败明细 |
| GET | `/api/field/orgs/{id}/members` | 单位成员分页：`keyword`、`duty`、`status` |
| POST | `/api/field/orgs/{id}/members` | 新增/恢复成员关系 |
| PUT | `/api/field/orgs/{id}/members/{memberId}` | 修改成员职责/状态 |

单位请求字段：`name`、`code`、`intro`、`status`。

成员请求字段：`userId`、`duty`（`MANAGER/WORKER/EXPERT`）、`status`
（`ACTIVE/INACTIVE`）。修改或停用本单位最后一个有效管理者会被拒绝。

## 调查项目

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/field/projects` | 项目分页：`orgId`、`keyword`、`status` |
| POST | `/api/field/projects` | 新建项目 |
| GET | `/api/field/projects/{id}` | 项目详情，含区域数/任务数 |
| PUT | `/api/field/projects/{id}` | 修改项目 |
| DELETE | `/api/field/projects/{id}` | 逻辑归档；有历史区域/任务时拒绝 |
| POST | `/api/field/projects/batch-delete` | 批量删除，返回成功/失败明细 |

字段：`orgId`、`name`、`leaderId`、`startAt`、`endAt`、`description`、
`status`（`ACTIVE/ARCHIVED`）。负责人必须是该单位有效成员。

## 作业区与分区

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/field/areas` | 作业区分页：`projectId`、`parentId`、`keyword`、`status`、`areaType` |
| POST | `/api/field/areas` | 新建作业区/一级分区 |
| GET | `/api/field/areas/{id}` | 详情，含边界、版本和子分区 |
| PUT | `/api/field/areas/{id}` | 修改并递增区域版本 |
| DELETE | `/api/field/areas/{id}` | 逻辑删除；有分区或任务时拒绝 |
| POST | `/api/field/areas/batch-delete` | 批量删除，返回成功/失败明细 |

请求字段：`projectId`、`parentId`、`areaNo`、`name`、`areaType`
（`RECT/POLYGON/CIRCLE`）、`centerLng`、`centerLat`、`radiusM`、
`boundaryJson`、`leaderId`、`habitat`、`focusSpecies`、`adminRegion`、
`description`、`status`、`version`、`allowOverlap`。

`RECT/POLYGON` 使用 GeoJSON Polygon，服务端校验闭合顶点、坐标范围、非零面积和自交；
`CIRCLE` 使用圆心与米制半径。分区必须完全位于父作业区。分区之间重叠默认拒绝，
管理者确认后可传 `allowOverlap=true`。更新时传入旧 `version` 做乐观并发校验。

## 任务与计划点

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/field/tasks` | 任务分页：`projectId`、`workAreaId`、`zoneId`、`executorId`、`executionType`、`status`、`priority`、`keyword` |
| POST | `/api/field/tasks` | 创建草稿任务、计划点或无人机计划 |
| GET | `/api/field/tasks/{id}` | 任务详情，含计划点 |
| PUT | `/api/field/tasks/{id}` | 修改未发布草稿 |
| POST | `/api/field/tasks/{id}/publish` | 服务端复核并锁定 `snapshot_version`、`plan_json` |
| POST | `/api/field/tasks/{id}/reassign` | 重新分派待接收/待开始任务，必须填写原因 |
| POST | `/api/field/tasks/{id}/cancel` | 取消草稿、待接收或待开始任务，必须填写原因 |
| DELETE | `/api/field/tasks/{id}` | 只允许删除未发布草稿 |
| POST | `/api/field/tasks/batch-delete` | 批量删除，返回成功/失败明细 |

请求字段：`projectId`、`workAreaId`、`zoneId`、`taskNo`、`name`、
`executionType`（`GROUND/UAV`）、`targetSpecies`、`objective`、`priority`
（`LOW/NORMAL/HIGH/URGENT`）、`leaderId`、`executorId`、`startAt`、`endAt`、
`materialRequirement`、`taskBoundaryJson`、`surveyAreaJson`、`takeoffLng`、
`takeoffLat`、`plannedRouteJson`、`imageRequirement`、`sites`。

计划点 `sites` 字段：`seqNo`、`name`、`siteType`（`POINT/LINE`）、`lng`、
`lat`、`lineJson`、`required`、`radiusM`（30–300）、`minPhotoCount`（0–20）、
`habitat`、`description`。

发布校验：

- 区域有效、边界合法，时间先后正确，负责人和执行人属于本单位有效成员；
- 任务范围、无人机普查区域、起降点、样线和计划点不得越出所选作业区/分区；
- 地面任务至少 1 个坐标计划点；无人机任务须有普查区域、起降点和计划样线；
- 发布后计划不可直接修改，`plan_json` 保存区域版本、任务要求与点位快照。
- 发布、重新分派和取消会通过 M5 `NotificationService` 生成真实站内通知。

重新分派请求：`executorId`、`reason`。新执行人员必须属于该单位且为有效成员；
重新分派后任务回到 `PENDING_ACCEPT`，待新执行人员确认。

取消请求：`reason`。只有 `DRAFT`、`PENDING_ACCEPT`、`PENDING_START` 状态可取消；
进入现场执行后的任务必须走成果验收/补正流程，不能直接取消。

任务状态：`DRAFT`、`PENDING_ACCEPT`、`PENDING_START`、`IN_PROGRESS`、
`PENDING_ACCEPTANCE`、`COMPLETED`、`NEED_FIX`、`CANCELLED`。

## 给 M8 的跨模块接口

M8 不得直接注入 M7 Mapper，可使用以下公共接口：

- `TaskReadService.getPublishedTask(taskId)`：读取已发布任务快照。
- `SurveySiteReadService.listPublishedSites(taskId)`：从 `plan_json` 读取锁定点位。
- `SurveySiteReadService.countRequiredSites(taskId)`：统计必到点。
- `OrgMembershipQueryService.findActiveOrgIds(userId)`：读取用户有效单位范围。
- `OrgMembershipQueryService.findActiveManagedOrgIds(userId)`：读取用户可管理单位范围。

## 仍需团队确认

- 30 个接口已录入 Apifox；前端和 M8 如发现字段/状态不一致，应在 Apifox 发起评审后同步后端。
- M1 `UserQueryServiceImpl` 尚未把 M7 `org_member` 写入 `LoginUser.orgIds`，需要 M1 注入
  `OrgMembershipQueryService` 后完成会话级单位范围统一。
- M1 `UserQueryService` 目前没有批量查询用户名/真实姓名的公共方法，因此成员列表、项目负责人和
  任务执行人的名称字段暂为空；需 M1 增加批量用户摘要查询接口后再回填，M7 不直接联表读取
  `sys_user`。
- M8 需要确认最终使用 `TaskReadService`/`SurveySiteReadService`，并停止以前端传入点位数作为
  验收依据的临时方案。
- 任务书要求“将作业人员加入项目”，当前六张 M7 表清单没有项目成员关系表；当前只校验执行人
  属于项目所属单位。若课程验收明确要求项目级成员名单，需要团队同意新增 `field_project_member`
  表或增加对应成员字段。
- 前端 `src/api/request.ts`、统一表格和桌面/移动路由基座尚未由 M1 合入，页面端暂不能通过统一
  HTTP 客户端完成可运行联调。
