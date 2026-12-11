# M9 Audit 初版：安装、协作与验收

基于用户上传的最新版 backend（HEAD 截图 966dfba）。只新增 module/audit、mapper/audit、M9 独立 SQL 和 docs/m9；不修改公共 Spring 配置、pom.xml、其他成员代码或 01_schema.sql。

## 安装
1. 在 feature-overview-classic 分支确认工作区干净；把压缩包内 sql、src、docs 合并到 backend 根目录。如果出现同名文件覆盖提示，先停止核对。
2. Workbench 连接本地 senzhi_db，确认 M1 基础表存在、三张 M9 表不存在，执行 sql/m9_audit_schema.sql。不要在共享/生产库执行，不重跑全库建表。API 配置表为下一阶段预留，当前不提供接口，不存真实密钥。将独立 DDL 交 M1 汇总评审。
3. 在工程根目录执行 mvn clean package -DskipTests。成功后停止旧 Tomcat，重新部署实际生成的 WAR（本地原 context 为 senzhi，HTTP 2008）。启动后先验证 M1 登录。此前 HTTP 500 尚未确定原因；如果仍出现，提供最新业务日志的异常堆栈。不要绕过真实登录。
4. 将本目录 openapi-audit-stage1.json 导入团队 Apifox 的 M9 目录。只选本文档的六个接口，不覆盖其他模块。不直接提交或合并到 main。

## 数据结构和权限（初版决策）
- sys_operation_log：谁、何时、做什么、对象ID、执行角色、源/目标单位、结果、批量数量和受控失败原因。操作结果 SUCCESS/PARTIAL/FAILURE；未知角色或单位置空，绝不猜测。
- sys_biz_history：对象ID、原/新状态、实际操作者、执行角色、源/目标单位、受控原因、时间。详细业务意见保留在对应业务模块，不把任意文本复制进审计表。
- 两类日志归档只改变 is_deleted，并记录 archived_by/archived_at，保留原行；默认列表排除归档记录，includeArchived=true 可查全部。ID 为历史快照，未使用会级联删除记录的外键。
- sys_api_config：暂定接口类型、名称、URL、模型、加密密钥、调用模式、启用状态、超时、更新时间和操作人。字段细节、加密及 M3/M4 读配置接口下一阶段确认。禁止明文写入密钥字段。
- 六个审计 HTTP 接口初版全部仅 SUPER_ADMIN 可用。SYS_ADMIN 的数据范围/归档权限尚未确认，因此暂不开放全域日志，后续与组长协调。跨模块内部 Service 不替代原业务权限检查。

## 文件与基础知识
- entity：普通 JavaBean，属性对应表字段，getter/setter 读写属性。
- dto/AuditPageQuery：继承小组 PageQuery，添加用户、业务、时间筛选。
- mapper：Java 接口；resources/mapper/audit XML 中写 INSERT、SELECT、UPDATE；#{} 是 MyBatis 参数绑定。
- service/AuditQueryService：查询前做权限检查，先查总数再查本页，超页回退；归档逐项循环，返回公共 BatchDeleteResult。
- controller/AuditController：GET 查询、POST 归档，Result 统一 JSON，RequireRoles 使用 M1 拦截器。
- annotation/AuditLog：自定义注解，告诉切面哪些公开方法需要审计。
- aspect/AuditLogAspect：@Around 执行原方法，保留结果及异常；只提取明确的 Long ID、角色及结构化批量回执。不是 Servlet 的拦截器，不记录整个请求。
- AuditRecordService：REQUIRES_NEW 单独保存日志；保存失败只写固定错误提示，不伪造业务失败。需通过监控/日志发现写入失败。
- BizHistoryService：公共状态历史接口，MANDATORY 要求调用方已有事务，原业务回滚时状态历史一并回滚。

## 其他成员如何接入（接口草案，需通知成员）
对最外层 Controller 或最外层事务 Service 的 public 方法添加注解，不要同时标注调用链上多个方法，不要用于同类内部自调用。示例：
```java
@AuditLog(bizType = "TASK", operation = "ASSIGN", idArg = 0,
          sourceOrgArg = 1, targetOrgArg = 2, role = "ORG_ADMIN")
public void assign(Long taskId, Long sourceOrgId, Long targetOrgId) {
    // 原业务代码：先验证权限，再操作数据库
}
```
参数下标从0开始；仅当该参数确实为对应 Long ID 时指定，不要拿其他数字/坐标填充。多角色用 roleArg 指定由服务端权限判断得到的 RoleCode 参数，或显式静态 role。实际角色未明确时日志字段为空。当前设计不支持在已有事务内嵌套标记（会告警并跳过内层日志）；应标注外层入口以便记录最终结果。失败只记录受控代码（如 BUSINESS_409），批量失败细节保留ID和受控原因；无法识别的自由文本原因记为 ITEM_FAILED。可协商扩充原因代码，但不写异常原文、密码、API Key、请求体和坐标。

业务状态变化由对应成员在已有 @Transactional 方法、完成原权限检查后调用：
```java
bizHistoryService.record("TASK", taskId, "ASSIGNED", "IN_PROGRESS",
    RoleCode.FIELD_WORKER, sourceOrgId, targetOrgId, HistoryReason.SUBMIT);
```
示例状态/角色仅说明调用形式，真实取值必须遵循模块状态机。旧状态、新状态、单位和角色必须来自服务端真实业务处理结果，不从用户任意输入直接取值。调用方负责判定状态转换是否合法。当前原因枚举可与其他成员协商扩充。不要直接注入 M9 Mapper。尚未修改 M1–M8 业务代码，也未对这些调用做真实联调。

## 本地测试（真实数据待实测）
- GET /api/admin/logs 未登录应401；普通用户登录后应403；超级管理员登录后应200。
- 使用 Apifox 登录并保持同一会话 Cookie，再测试 GET /api/admin/logs?page=1&pageSize=20，历史接口同理。
- 空库的列表允许为空。为测试可先在超管会话发送 POST /api/admin/logs/batch-archive，JSON {"ids":[999999999],"reason":"ADMIN_ARCHIVE"}（先确认该ID不存在）。返回成功数0失败数1；随后刷新日志列表应自动出现一条 ARCHIVE/FAILURE 日志（无需人工插入日志）。
- 用返回的日志ID，再执行一次归档。原记录应从默认列表消失，includeArchived=true 能查到 isDeleted=1，并有 archivedBy、archivedAt；本次操作本身另产生审计日志。
- 对历史接口进行分页及空数据测试。真实状态变更历史需 M7/M8/M6 等成员调用 BizHistoryService，当前暂不能宣称验收完成。
- Workbench 检查 SELECT id,user_id,role_code,biz_type,operation,result,success_count,fail_count,error_code,is_deleted FROM sys_operation_log ORDER BY id DESC; 核对真实记录。

## 已执行的离线检查
在上传的最新源码、上传 WAR 内依赖和本环境 Servlet API 下，以 javac --release 8 编译全部生产 Java 源码（306 个原始 + 13 个新增），成功。使用 MyBatis XMLMapperBuilder 解析两个新增映射，成功。使用 Spring AspectJProxyFactory 和内存记录替身验证批量部分失败、操作者/角色、跨单位标记、异常传递及敏感参数未进入失败细节，成功。没有运行用户本地 Maven、Tomcat、MySQL 或 Apifox；没有测试实际父子容器代理、真实事务提交及 M1–M8 接入。上述测试仍需实际验收。
