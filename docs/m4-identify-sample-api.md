# M4 识图 / 知音 / 样本中心 接口契约（草案）

> 归属模块：M4（分支 `feature-identify-sample`）
> 维护人：M4；本文件为 Apifox 同步前的评审稿，字段变更须同步 Apifox 项目 `森知平台API`（ID 9108143）。
> 统一前缀 `/api`，统一响应体 `{ code, message, data }`，`code=200` 表示成功；未登录由拦截器返回 `401`，无权限返回 `403`。

## 1. 业务约定

| 约定 | 说明 |
| :--- | :--- |
| 上传与识别分离 | 上传只产生 `sys_file`（M1）；“开始识别”只产生识别任务与候选结果，**不产生样本**。 |
| 样本产生时机 | 只有“保存观察 / 转存样本”才写 `bio_species_sample`。 |
| 一份媒体一条样本 | `UNIQUE(file_id)`；同一 `fileId` 重复保存直接返回既有样本 ID（幂等）。 |
| 待鉴定 | 样本 `speciesId` 为空即待鉴定，列表可用 `pendingOnly=true` 单列。 |
| 模拟标识 | 识别引擎默认 `MOCK`，返回 `mockFlag=1` 与 `engine=MOCK`，前端必须显著标注“模拟结果”。 |
| 权限 | 普通用户仅能读写本人任务/样本；`SUPER_ADMIN`、`SYS_ADMIN` 可查看与删除全部。 |
| 删除 | 全部为逻辑删除（`is_deleted=1`），拒绝物理级联删除。 |
| 统计口径 | 只计 `is_deleted=0`；一份媒体按一条样本计数；统计一律 `COUNT(DISTINCT 有效 ID)` 去重，逻辑删除不计入。 |
| 异常输出 | 业务异常与参数校验异常统一由 M1 `GlobalExceptionHandler` 输出 `{ code, message, data:null }`，M4 不再自带 `@RestControllerAdvice`。 |

## 2. 枚举

- `identifyType`：`ANIMAL` 动物识别 / `PLANT` 植物识别 / `INDIVIDUAL` 个体比对 / `DRONE_COUNT` 无人机计数 / `AUDIO` 声音辨识
- `status`：`PENDING` / `PROCESSING` / `SUCCESS` / `FAILED`
- `engine`：`MOCK` 本地模拟 / `REMOTE` 外部接口
- `sampleType`：`IMAGE` 图像 / `AUDIO` 音频
- `sourceType`：`UPLOAD` 直接上传 / `IDENTIFY` 识别转存 / `OBSERVATION` 现场观察转存

## 3. 识别任务

### 3.1 创建识别任务

`POST /api/identify/tasks`

```json
{
  "fileId": 101,
  "identifyType": "PLANT",
  "targetCount": null,
  "simulateFail": false
}
```

| 字段 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| fileId | Long | 是 | 已上传文件 ID（M1 文件服务返回） |
| identifyType | String | 是 | 见枚举；`AUDIO` 用于知音 |
| targetCount | Integer | 否 | 仅 `DRONE_COUNT` 有效，1-100；其余类型传值将被拒绝 |
| simulateFail | Boolean | 否 | 演示用失败注入，仅 MOCK 引擎生效 |

响应 `data` 为新任务 ID（Long）。**同步执行**：返回时任务已是 `SUCCESS` 或 `FAILED`，前端直接查一次详情即可，无需轮询。

### 3.2 任务详情

`GET /api/identify/tasks/{id}`

```json
{
  "id": 1001,
  "userId": 1,
  "fileId": 101,
  "identifyType": "PLANT",
  "identifyTypeName": "植物识别",
  "status": "SUCCESS",
  "statusName": "识别成功",
  "engine": "MOCK",
  "engineName": "本地模拟",
  "mockFlag": true,
  "targetCount": null,
  "retryOfTaskId": null,
  "errorMsg": null,
  "startedAt": "2026-12-01 09:15:01",
  "finishedAt": "2026-12-01 09:15:03",
  "createdAt": "2026-12-01 09:15:01",
  "results": [
    {
      "id": 2001,
      "rankNo": 1,
      "speciesId": null,
      "speciesName": "银杏",
      "latinName": "Ginkgo biloba",
      "score": 98.20,
      "bboxJson": null,
      "individualCode": null
    }
  ]
}
```

说明：`results` 按 `rankNo` 升序，一行一个候选；无人机计数时每行对应一个目标框（`bboxJson`，归一化坐标 0-1）。`speciesId` 目前为 `null`（M2 物种表未就绪），仅返回名称快照。

### 3.3 识别历史分页

`GET /api/identify/tasks?identifyType=PLANT&status=SUCCESS&page=1&size=20&mineOnly=false`

返回统一分页结构 `{ records, total, page, pageSize, totalPages }`；普通用户强制只返回本人任务。

### 3.4 失败重试

`POST /api/identify/tasks/{id}/retry`

仅 `FAILED` 任务可重试；新建任务并以 `retryOfTaskId` 关联原任务，原任务与原结果保留不覆盖。返回新任务详情。

## 4. 样本中心

### 4.1 保存样本

`POST /api/samples`

```json
{
  "fileId": 101,
  "speciesId": null,
  "sampleType": "IMAGE",
  "sourceType": "IDENTIFY",
  "identifyTaskId": 1001,
  "observationId": null,
  "observerId": 1,
  "collectedAt": "2026-12-01 09:16:00",
  "remark": "植物识别结果转存"
}
```

`sourceType=IDENTIFY` 必须带 `identifyTaskId`；`sourceType=OBSERVATION` 必须带 `observationId`；缺省 `UPLOAD`。返回样本 ID（已存在则返回既有 ID）。

识别转存会校验：任务存在、属于当前用户、状态为 `SUCCESS`，且样本介质与识别类型匹配（`AUDIO` 任务只能转存音频样本，其余类型只能是图像样本）；不满足分别返回 `404` / `403` / `400`。

幂等与补种：同一 `fileId` 再次保存返回既有样本 ID。若既有样本仍是待鉴定（`speciesId=null`）且本次请求带 `speciesId`，则补全该样本的物种（此时 `sampleType` 可省略，服务层沿用原样本介质）；若既有样本已确定物种且与本次不一致，返回 `409`，不会静默改写。
归属校验：若该 `fileId` 已被**其他用户**登记为样本，保存返回 `409`「该媒体已被其他用户登记为样本（样本 #id）」，避免出现“保存成功却看不到详情”的情况。

### 4.2 样本列表

`GET /api/samples?sampleType=AUDIO&speciesId=&pendingOnly=true&keyword=&page=1&size=20`

支持 `sampleType`、`sourceType`、`speciesId`、`pendingOnly`、`observerId`、`keyword`（备注模糊）筛选；普通用户只看本人。列表与详情的 `SampleVO` 通过 `SpeciesReadService` 批量补齐 `speciesName`（物种不存在时为空，待鉴定样本为 `null`）。

### 4.3 样本详情 / 删除 / 批量删除

- `GET /api/samples/{id}`
- `DELETE /api/samples/{id}`：逻辑删除
- `POST /api/samples/batch-delete`：`{ "ids": [3001, 3002], "reason": "重复样本" }`
  回执 `{ successCount, failCount, failures: [{ id, name, reason }] }`，单次最多 100 条。

### 4.4 样本统计

`GET /api/samples/stats?speciesIds=1,2,3`（`speciesIds` 可省略）

```json
{
  "totalCount": 40,
  "imageCount": 20,
  "audioCount": 20,
  "pendingCount": 4,
  "speciesStats": [
    { "speciesId": null, "speciesName": null, "imageCount": 2, "audioCount": 2, "totalCount": 4 },
    { "speciesId": 9, "speciesName": "喜鹊", "imageCount": 1, "audioCount": 2, "totalCount": 3 },
    { "speciesId": 29, "speciesName": "银杏", "imageCount": 1, "audioCount": 0, "totalCount": 1 }
  ]
}
```

统计与列表使用同一数据范围：普通用户只统计本人（`created_by`）创建的样本，`SYS_ADMIN`/`SUPER_ADMIN` 统计全量，因此普通用户的卡片数与列表 `total` 一致。传入 `speciesIds` 时按给定顺序为每个物种补 0 值行（植物无音频返回 0），`M9` 概览卡片可直接复用该接口。`speciesName` 经 `SpeciesReadService` 批量补齐，该接口不可用时仅缺名称、不影响计数。统计口径为 `COUNT(DISTINCT id)`，逻辑删除不计入。

## 5. 待对齐事项

1. `speciesId` 回填：M2 `SpeciesReadService` 已提供 `getBrief` / `exists` / `listBriefByIds`，样本统计与列表的 `speciesName` 已接入；识别结果的 `speciesId` 仍存快照，待确认识别引擎输出与物种表映射规则后回填。
2. 文件校验：M4 只接收 `fileId`，上传合法性（扩展名/大小/魔数/安全重命名）由 M1 `FileService` 负责。
3. 复核流转：`biz_verification` 归 M6；“请专家复核”入口由 M6 提供，M4 只保留按钮位。
4. 执行方式：当前固定同步执行；若接入真实远程模型，再引入异步队列与任务轮询。
