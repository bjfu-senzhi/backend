# M7 零基础代码与答辩指南

本文档面向“没有系统学过 Java Web”的情况。目标不是让你背完整技术体系，而是让你能指着代码说清楚：

1. 用户点击页面后发生了什么；
2. 请求如何进入 Java 后端；
3. 业务规则在哪里；
4. SQL 如何执行；
5. 为什么要事务、权限和逻辑删除。

---

## 1. 先理解一个最简单的模型

可以把系统想成饭店：

- 前端页面：点菜的人。
- Controller：服务员，接收客人点什么。
- Service：后厨主管，决定这道菜能不能做。
- Mapper/XML：真正去仓库取食材的人。
- MySQL：仓库。
- Result：把做好的菜统一装盘送回去。

一次请求的顺序：

```text
页面
→ 前端 API
→ HTTP 请求
→ Controller
→ Service
→ Mapper
→ MySQL
→ 原路返回 JSON
```

---

## 2. 一定要认识的 8 个 Java Web 名词

| 名词 | 简单解释 | 本项目例子 |
| --- | --- | --- |
| Controller | 接收请求的入口 | `OrganizationController` |
| Service | 写业务规则的地方 | `OrgServiceImpl` |
| Mapper | 数据库操作接口 | `OrganizationMapper` |
| Mapper XML | 真正写 SQL 的文件 | `OrganizationMapper.xml` |
| DTO | 接收前端参数的 Java 类 | `OrgSaveRequest` |
| VO | 返回前端的展示数据 | `OrganizationVO` |
| HttpSession | 服务器保存登录用户的地方 | `AuthInterceptor` |
| `@Transactional` | 多步数据库操作要么全成功、要么全失败 | 任务发布 |

---

## 3. 最简单的答辩例子：单位分页列表

### 3.1 页面发起查询

代码：`senzhi-frontend-git/src/pages/org/OrganizationPage.tsx`

页面准备三个参数：

```text
page = 1
pageSize = 10
keyword = 北京
```

然后调用：

```ts
listOrganizations({ page, pageSize, keyword })
```

### 3.2 前端 API 拼 URL

代码：`senzhi-frontend-git/src/api/orgAreaPlan.ts`

```ts
request(`/field/orgs${toQuery(...)}`)
```

最终请求：

```http
GET /api/field/orgs?page=1&pageSize=10&keyword=北京
```

### 3.3 Controller 接收请求

代码：`OrganizationController.java`

```java
@GetMapping
public Result<PageResult<OrganizationVO>> page(@Valid OrgQuery query) {
    return Result.ok(
        orgService.pageOrganizations(
            query,
            accessService.requireCurrent()
        )
    );
}
```

这里只做三件事：

1. 接收参数；
2. 调用 Service；
3. 包装统一响应。

### 3.4 Service 执行业务

代码：`OrgServiceImpl.java`

Service 先查总条数，再查当前页数据：

```java
long total = organizationMapper.countPage(...);
List<OrganizationVO> rows = organizationMapper.selectPage(...);
return PageResult.of(rows, total, page, pageSize);
```

### 3.5 Mapper XML 执行 SQL

代码：`OrganizationMapper.xml`

核心 SQL：

```sql
SELECT ...
FROM org_organization
WHERE is_deleted = 0
LIMIT offset, pageSize
```

`#{}` 是预编译参数，可以防止 SQL 注入。

### 3.6 返回前端

后端返回：

```json
{
  "code": 200,
  "message": "OK",
  "data": {
    "records": [],
    "total": 2,
    "page": 1,
    "pageSize": 10,
    "totalPages": 1
  }
}
```

前端把 `data.records` 显示成桌面表格或移动卡片。

---

## 4. 第二个重点例子：任务发布

任务发布的流程比列表复杂，但答辩时只需要记住 6 句话：

1. 只有草稿任务可以发布。
2. 当前用户必须能管理任务所属单位。
3. 服务端重新检查人员、时间、点位、边界和材料要求。
4. 生成 `V1` 版本和一份 JSON 计划快照。
5. 条件更新数据库，防止重复发布。
6. 给执行人员发送站内通知。

对应代码：

```text
TaskPlanController.publish
→ TaskPlanServiceImpl.publish
→ validateForPublish
→ buildSnapshot
→ TaskMapper.publish
→ NotificationService.send
```

最重要的一句话：

> 发布后的计划不能直接改，否则现场人员看到的内容和最后验收依据会发生变化。

代码中的状态判断也已经拆成容易读的方法：

- `isUnpublishedDraft(task)`：是不是未发布草稿。
- `canReassign(task)`：能不能重新分派。
- `canCancel(task)`：能不能取消。

---

## 5. 单位数据隔离怎么解释

系统不仅看“是不是单位管理员”，还看“管理哪个单位”。

代码：`OrgAccessScope.java`

```java
canReadOrg(orgId)
canManageOrg(orgId)
```

可以这样答辩：

> 系统角色决定用户能不能进入单位管理功能，`org_member` 决定他能操作哪个单位。即使前端修改 orgId，Service 还会再检查一次，所以不能越权操作其他单位。

---

## 6. 边界校验怎么解释

不需要解释全部数学细节，只需说清楚四步：

1. 边界必须是合法 GeoJSON。
2. 经纬度必须在合法范围内。
3. 多边形必须闭合、面积大于 0、不能自交。
4. 分区和计划点不能越出父区域。

代码：`GeoBoundarySupport.java`

答辩时不要逐行念算法，只要打开 `normalizePolygon` 和 `contains` 两个方法说明即可。

---

## 7. 为什么使用逻辑删除

代码里的删除通常是：

```sql
UPDATE ...
SET is_deleted = 1
```

不是：

```sql
DELETE FROM ...
```

原因：

> 任务、区域和单位可能已经被观察记录、样本、验收和日志引用。物理删除会破坏历史数据，所以只隐藏，不真正删除。

---

## 8. 答辩演示顺序

建议只演示这 7 步：

1. 登录单位 A 管理者。
2. 打开单位列表，说明分页和单位隔离。
3. 打开项目列表，说明 Controller-Service-Mapper 调用链。
4. 新建作业区，展示经纬度和 GeoJSON 边界。
5. 新建地面任务，添加计划点。
6. 发布任务，说明状态变成“待接收”，计划生成快照。
7. 说明重新分派会发送站内通知。

---

## 9. 最可能被问的 10 个问题

### Q1：Controller、Service、Mapper 分别做什么？

- Controller：接收请求、返回 JSON。
- Service：业务规则和事务。
- Mapper：访问数据库。

### Q2：为什么要统一响应结构？

因为前端可以用同一套代码处理成功、错误和分页，不用每个接口写不同逻辑。

### Q3：为什么参数在后端还要校验？

前端校验只是方便用户，用户可以绕过前端直接发请求，所以后端必须最终校验。

### Q4：单位数据隔离怎么做？

系统角色加 `org_member` 单位成员关系，Service 再检查单位范围。

### Q5：为什么发布任务要加事务？

任务状态、快照、通知需要在同一个事务里保持一致。

### Q6：如何防止重复发布？

SQL 条件只有 `DRAFT` 和 `snapshot_version IS NULL` 才能更新，受影响行数为 0 就返回冲突。

### Q7：为什么快照用 JSON？

快照需要保存发布当时完整计划，JSON 适合一次性保存和 M8 读取。

### Q8：为什么删除不直接删数据库？

为了保留历史任务、样本、验收和审计记录。

### Q9：`#{}` 和 `${}` 有什么区别？

`#{}` 是预编译参数，能防 SQL 注入；`${}` 是直接拼字符串，业务查询应避免使用。

### Q10：桌面端和移动端是不是两套后端？

不是。两端共用同一套 API 和 Service，只是页面布局不同。

---

## 10. 答辩注意事项

- 不会的细节不要编，直接说“这部分当前是扩展点”。
- 先说业务流程，再打开代码，不要一上来念注解。
- 不要把所有状态流转都说成已完成。M7 明确完成发布、重新分派和取消；M8 负责现场执行状态。
- 老师问算法时，优先解释“为什么校验”，不强行推导公式。
- 老师问代码时，按 `Controller → Service → Mapper → XML` 顺序打开。

