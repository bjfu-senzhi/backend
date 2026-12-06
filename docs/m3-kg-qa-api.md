# M3 知识关系图谱 / 知道问答 接口契约

> 归属：M3（`feature-kg-qa`）　维护：辛昊桐
> 统一前缀 `/api`，响应体 `{ code, message, data }`，鉴权走 `HttpSession` + `@RequireLogin`。

## 一、知识关系图谱

### 1.1 按物种取图谱

```
GET /api/kg/graph/species/{speciesId}
```

`speciesId` 为 `bio_species.id`。若该物种尚未建立知识实体，返回 `data.nodeCount = 0` 的空图（前端提示"暂无关系数据"），不报错。

响应 `data`：

```json
{
  "centerEntityId": 5,
  "centerName": "大熊猫",
  "nodes": [
    {"id": "SPECIES-5", "label": "大熊猫", "entityType": "SPECIES", "entityId": 5, "refId": 5, "size": 46},
    {"id": "HABITAT-105", "label": "亚高山竹林", "entityType": "HABITAT", "entityId": 105, "refId": null, "size": 21}
  ],
  "edges": [
    {"source": "SPECIES-5", "target": "HABITAT-105", "predicate": "HABITAT", "label": "栖息于", "weight": 3}
  ],
  "nodeCount": 6,
  "edgeCount": 5
}
```

### 1.2 按知识实体取图谱

```
GET /api/kg/graph/entity?entityId=105
```

用于"点击生境节点，查看该生境及关联物种"。

### 1.3 全局图谱

```
GET /api/kg/graph/global
```

### 关系取值约定

| predicate | 中文 | 说明 |
|---|---|---|
| `HABITAT` | 栖息于 | 物种 → 生境 |
| `FOOD` | 取食 | 物种 → 食物 |
| `CLASSIFY` | 属于分类 | 物种 → 分类单元 |
| `OBSERVED_AT` | 观测于 | 物种 → 观察点位 |
| `RELATED` | 相关物种 | 物种 → 物种 |

---

## 二、知道问答

### 2.1 提问

```
POST /api/qa/ask
Content-Type: application/json

{"sessionId": null, "question": "如何提交有效的野外观察记录？"}
```

`sessionId` 为空则新建会话，否则在该会话中续问。

响应 `data`：

```json
{
  "sessionId": 1,
  "userMsgId": 1,
  "answerMsgId": 2,
  "question": "如何提交有效的野外观察记录？",
  "answer": "一条有效的观察记录应包含：……",
  "answerMode": "MATCHED",
  "mock": true,
  "refs": [
    {"refType": "ENTITY", "refId": 31, "refTitle": "如何提交有效的野外观察记录？", "refUrl": "/kg/entity/31"}
  ],
  "suggestions": []
}
```

**约定**：
- `answerMode`：`MATCHED` 命中知识条目 / `NO_MATCH` 未命中；
- `mock` 恒为 `true`：当前实现为"关键词匹配 + 模板回答"，前端**必须**展示"模拟/模板回答"标识；
- 未命中时 `suggestions` 返回 3 条建议问法，前端应同时给出图鉴检索与专家提问入口。

### 2.2 会话列表 / 历史 / 删除

```
GET    /api/qa/sessions
GET    /api/qa/messages?sessionId=1
DELETE /api/qa/sessions/{id}
```

历史消息中每条 ASSISTANT 记录都带回 `refs`，前端"来源"区域直接渲染链接。

### 2.3 转交专家

```
POST /api/qa/messages/{messageId}/transfer

{"background": "11 月 20 日下午在校园拍到一株银杏，照片已上传，想确认记录是否合格。"}
```

要求 `background` 不少于 5 字；当前实现记录转接意图并保留原智能回答，
M6 的 `ExpertQuestionCreateService` 就绪后在此处创建正式专家问题（已留注释）。

---

## 三、错误码

| code | 场景 |
|---|---|
| 400 | 问题为空、背景过短、参数缺失 |
| 403 | 访问他人会话 |
| 404 | 会话/知识实体不存在 |
| 409 | 业务状态冲突（预留） |

---

## 四、待联调事项

1. `kg_entity.ref_id` 的物种校验：等 M2 提供 `SpeciesReadService` 后在
   `KgGraphServiceImpl.graphBySpecies` 与关系写入前调用，禁止直接读 `bio_species`；
2. 转专家：等 M6 提供 `ExpertQuestionCreateService` 后替换 `QaServiceImpl.transferToExpert` 内部实现；
3. 字段命名与 Apifox「森知平台API」文档保持一致，如有出入以 Apifox 为准。
