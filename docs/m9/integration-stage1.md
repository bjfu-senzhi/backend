# M9 跨模块接入（验收版）

- 原有 HTTP 接口不变，不新增数据库表。M3/M4 通过 ApiRuntimeService 读取配置，禁止跨模块直接注入 M9 Mapper。
- 每类接口优先选启用且未删除的最新配置（updated_at、id 倒序）。无未删除配置时保持原模拟模式；有配置但全部停用时禁止调用。REAL 尚无厂商协议/适配器，明确拒绝，不返回假真实结果。readRealKey 是内部解密方法，当前没有实际远程请求。超时字段仍为配置值，模拟引擎不使用网络超时。
- QA /api/qa/ask 在保存会话前校验模式，配置停用或 REAL 返回409。正常模板回答保留 mock=true。识别/声音任务在执行时校验，阻断时任务为 FAILED；创建接口仍返回任务ID，需查询详情。识别失败可重试。
- QA CALL 由 AOP 记录，识别 CREATE/RETRY 与 MOCK_CALL/CONFIG_BLOCKED 分开记录。后者在任务事务提交后记录实际成功/失败。不会记录提问、媒体内容、密钥、坐标、异常原文。原 API_CONFIG CREATE 日志现在能从返回 Map 的 Long id 提取对象ID。
- 关键入口接入：M1 用户管理、M2 物种及修订、M5 社区审核/举报、M3 问答、M4 识别、M6 专家认证/问答/复核、M7 任务计划、M8 观察/无人机/验收。非所有写接口均已覆盖。M7 新建、发布、改派、取消在原事务内记录 TASK 状态历史，改派和取消加行锁保证旧状态准确；改派即使状态相同也记录分派事件。M6 专家复核决定、M8 验收审核也在原事务内记录状态历史。其余业务的状态历史尚未接入，不能宣称全系统历史已覆盖。
- 代码以用户提供的 backend_latest.zip + 已验收 M9 Audit/API Config 为基线，使用 git apply --check 防止覆盖其他成员的更新；检查失败时停止并提供输出，不强制覆盖。
- 测试建议：超管创建启用的 QA MOCK 配置；调用 POST /api/qa/ask {"question":"银杏有什么特征？"}，确认 mock=true；停用后同一请求409；重新启用或删除测试配置。用 GET /api/admin/logs?bizType=QA 查看 CALL SUCCESS/FAILURE。M3 数据库缺表时先使用项目原始 m3_kg_qa.sql 和对应种子脚本（确认无覆盖风险）。
- M7 测试：新建独立草稿 POST /api/field/tasks，使用真实有效项目/作业区 ID，取消 POST /api/field/tasks/{id}/cancel {"reason":"M9验收测试"}。GET /api/admin/biz-history?bizType=TASK&bizId={id} 应看到 null→DRAFT、DRAFT→CANCELLED。不要修改原始演示任务。
