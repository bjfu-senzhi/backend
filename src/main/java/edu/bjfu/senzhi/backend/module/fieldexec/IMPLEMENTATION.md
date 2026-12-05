# M8 现场执行模块 — 实现说明

分支：`feature-field-exec-dingqian`　负责人：丁淇安、李海波

## 一、实现了什么

按看板任务卡 #14「实现野外采集、GPS 核验与成果验收导出」，实现了 M8 的四块业务：

| 功能 | 说明 | 对应任务书 |
|---|---|---|
| GPS 到达核验 | 移动端上报定位 → 服务端算距离、判定到没到现场 | 7(2) 移动 GPS 定位 |
| 现场观察采集 | 记录观察内容、拍照、关联 GPS 核验；媒体经 M4 服务入库 | 7(6) 地面走查采集 |
| 成果验收 | 核验必到点/材料完整性后提交；管理者通过或退回需补正 | 7(8) 成果核验验收 |
| 无人机架次 | 架次编号、时间、异常、原始影像（加分项） | 7(7) 无人机架次 |

## 二、关键设计（老师会查的红线）

1. **坐标统一 WGS84 六位小数**：所有经纬度入库前 `setScale(6, HALF_UP)`。
2. **原始实测值与人工修正值分开存**：`measure_lng/lat` 与 `corrected_lng/lat` 两个字段，互不覆盖。
3. **人工补位不得冒充 GPS 实测**：补位/地图选点/手工输入/模拟一律 `is_gps_actual=0`，核验结果置 `EXCEPTION`，**不自动判到达**。
4. **精度不足不判到达**：精度超过阈值（默认 100m）返回 `LOW_ACCURACY`。
5. **到达半径 30~300 米**：越界参数直接拒绝。
6. **提交验收服务端自行核验**：不轻信前端传值，必须有 GPS 实测到达记录 + 已提交观察材料（或有管理者批准的例外），否则拒绝提交。
7. **退回保留历史**：需补正/驳回后重新提交会新建记录，`prev_acceptance_id` 指向上一版。
8. **跨模块隔离**：媒体样本通过 M4 的 `SampleWriteService` 写入，不直接注入 M4 的 Mapper。
9. **单位数据隔离 + 逻辑删除**：查询按 `unit_id` 过滤（超管/系统管理员/单位管理者除外），删除均为逻辑删除。
10. **事务保障**：所有多表/状态变更操作加 `@Transactional(rollbackFor = Exception.class)`。

## 三、接口清单

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/field/gps-checks` | 上报定位并核验到达 |
| GET | `/api/field/gps-checks` | 核验日志分页（可按 taskId/checkResult/executorId 筛选） |
| GET | `/api/field/gps-checks/{id}` | 核验详情 |
| POST | `/api/field/observations` | 保存草稿或提交观察（媒体经 M4 入库） |
| GET | `/api/field/observations` | 观察记录分页 |
| GET | `/api/field/observations/{id}` | 观察详情 |
| DELETE | `/api/field/observations/{id}` | 逻辑删除单条 |
| POST | `/api/field/observations/batch-delete` | 批量逻辑删除 |
| POST | `/api/field/acceptances/submit` | 提交验收（服务端核验完整性） |
| POST | `/api/field/acceptances/{id}/review` | 管理者审核（APPROVED/NEED_FIX/REJECTED） |
| GET | `/api/field/acceptances` / `{id}` | 验收列表/详情 |
| POST | `/api/field/drone-sorties` | 新增无人机架次（加分项） |
| GET | `/api/field/drone-sorties?taskId=` | 按任务查架次 |

统一返回结构 `{code, message, data}`，接口均需登录（`@RequireLogin`）。

## 四、依赖与待对接

- **M4**：`SampleWriteService.saveFromObservation()` 已接入（M4 已合并到 main）。
- **M7**：`field_task`、`field_survey_site` 尚未建表。当前 GPS 核验支持前端携带计划点坐标与半径用于联调；验收的"必到点总数"待 M7 就绪后接真实快照数据。
- **M5**：验收退回的通知（触发 M5 通知）暂未接入，接口预留。
- **M1**：`sql/08_field_exec_schema.sql` 为本模块 DDL，评审通过后由 M1 汇总进 `01_schema.sql`。

## 五、演示要点（周一中期检查）

1. 用作业人员账号登录，POST `/api/field/gps-checks` 上报一组坐标（可传 `source=SIMULATED` 演示模拟定位），展示到达判定。
2. 演示人工补位：传 `manualOverride=true` + `correctedLng/correctedLat` + `overrideReason`，展示 `is_gps_actual=false`、`check_result=EXCEPTION`（证明没冒充 GPS 实测）。
3. POST `/api/field/observations` 提交一条带媒体的观察记录。
4. POST `/api/field/acceptances/submit` 提交验收，展示完整性核验。
