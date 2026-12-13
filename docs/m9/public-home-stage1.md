# M9 公开首页聚合

## 部署
将本包 src、docs 合并到 backend 根目录。全部是新增文件，不覆盖现有 Overview 或 Audit 文件，不执行 DDL，不改其他模块。依赖现有 M1、M2、M5 表结构。`mvn clean package -DskipTests` 后按现有 Tomcat 部署方式更新 WAR。

## 接口
GET `/api/public/home?limit=6`（默认 6，范围 1～20）。无需登录，所有角色同一公开口径。返回 generatedAt、stats、recommendedSpecies、sciencePosts、communityPosts、locationPolicy。空列表返回 []，计数为 0。推荐按浏览量降序、ID 降序；帖子按首次发布时间、ID 降序。科普使用 SCIENCE，社区动态使用 OBSERVATION/IDENTIFY。统计不受 limit 影响。

## 安全口径
- 仅有效已发布物种；排除逻辑删除物种及直接所属分类。推荐字段不含生境、观察数据。
- 仅 PUBLISHED 且已有公开快照、未删除的帖子。M5 的 category 是可编辑字段，没有公开分类快照，因此待重审/退回的帖子暂不进入首页推荐及统计，避免未审核分类泄露；原社区公开详情逻辑不改。禁止回退到工作版本字段。正文通过已有社区详情接口查看，本接口不返回正文、作者 ID、观察关联 ID、审核意见等。
- 封面和物种图片只返回 PUBLIC 且未删除的 IMAGE 文件 ID；没有公开图片时为 null。前端可通过 `/api/files/{id}/preview` 读取，不能用内部存储路径。文件内容及用户自行发布的标题不做通用敏感信息识别或 EXIF 清理，仍依赖原模块的内容审核和文件权限。
- 现有 field_observation 表没有明确的公开授权字段，APPROVED 仅代表业务审核通过。因此公开首页不查询现场表，不返回精确坐标、边界、轨迹或行政区数据；locationPolicy.mode=HIDDEN。此为保守的完全隐藏策略，不是已实现公开区域地图。将来有明确公开授权后才能返回行政区或模糊位置。现有超管精确地图接口不改动。
- 首页门户前端归 M1；本包提供后端聚合。专家问答入口可使用现有 `/api/expert/questions/public`，物种详情 `/api/species/{id}`，帖子详情 `/api/community/posts/{id}`。不新增专家问答聚合或真实模型调用。

## 本地验收（实际结果由运行后填写）
1. 游客 GET `/api/public/home?limit=3`，code=200，三个列表均最多 3 条，stats 为全量公开计数，locationPolicy.mode=HIDDEN。
2. GET `/api/public/home?limit=0`，code=400。
3. MySQL Workbench 执行 public-home-check.sql，对比统计和推荐列表、公开快照及文件权限。若存在未审核或下架帖子，确认没有出现在响应中。无真实公开数据时返回空列表，不填造数据。
