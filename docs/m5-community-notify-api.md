# M5 社区、审核、举报与通知接口

统一响应结构为 `{ code, message, data }`，分页字段为
`{ records, total, page, pageSize, totalPages }`。

## 社区帖子

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/community/posts` | 公开 | 已发布帖子分页，可按分类、关键词筛选 |
| GET | `/api/community/posts/{id}` | 公开/本人/管理员 | 公开快照或本人工作版本 |
| GET | `/api/community/posts/{id}/comments` | 公开/本人/管理员 | 可见评论列表 |
| POST | `/api/community/posts` | 登录 | 新建草稿，可立即提交审核 |
| PUT | `/api/community/posts/{id}` | 作者 | 修改草稿、退回稿或已发布内容 |
| POST | `/api/community/posts/{id}/submit` | 作者 | 提交草稿/退回稿审核 |
| GET | `/api/community/my/posts` | 登录 | 我的帖子分页 |
| DELETE | `/api/community/posts/{id}` | 作者/管理员 | 逻辑删除 |
| POST | `/api/community/posts/batch-delete` | 登录 | 受控批量逻辑删除 |

帖子状态：`DRAFT`、`PENDING`、`PUBLISHED`、`RETURNED`、`TAKEN_DOWN`。

已发布内容修改时：

1. 工作版本写入 `title/content`；
2. 状态变为 `PENDING`；
3. 公共查询仍读取 `published_*` 快照；
4. 审核通过后才用工作版本替换公开快照。

## 评论与点赞

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/community/posts/{id}/comments` | 登录 | 发表评论 |
| DELETE | `/api/community/comments/{id}` | 作者/管理员 | 删除评论 |
| POST | `/api/community/comments/batch-delete` | 登录 | 批量删除评论 |
| POST | `/api/community/posts/{id}/like` | 登录 | 点赞/取消点赞切换 |

`cms_post_like(post_id,user_id)` 具有组合唯一约束；取消点赞采用逻辑删除，
再次点赞复用原记录。

## 审核与举报

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/community/admin/posts` | 系统管理员/超管 | 管理端帖子分页 |
| POST | `/api/community/admin/posts/{id}/review` | 系统管理员/超管 | `APPROVE/RETURN/TAKE_DOWN` |
| POST | `/api/community/reports` | 登录 | 举报帖子或评论 |
| GET | `/api/community/admin/reports` | 系统管理员/超管 | 举报分页 |
| POST | `/api/community/admin/reports/{id}/handle` | 系统管理员/超管 | `REPORT_ACCEPT/REPORT_REJECT` |
| GET | `/api/community/admin/reviews` | 系统管理员/超管 | 审核与状态流转记录 |

审核通过、退回、下架、举报受理均写入 `cms_content_review`，并通过
`NotificationService` 发送真实站内通知。

## 通知中心

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/notifications` | 当前用户通知分页，可筛选已读/未读与类型 |
| GET | `/api/notifications/unread-count` | 未读数量 |
| PUT | `/api/notifications/{id}/read` | 单条标记已读 |
| PUT | `/api/notifications/read-batch` | 批量标记已读 |
| DELETE | `/api/notifications/{id}` | 单条逻辑删除 |
| DELETE | `/api/notifications/batch` | 批量逻辑删除 |

其他模块发送通知时只调用：

```java
notificationService.send(
    recipientId, type, title, content, bizType, bizId, linkUrl
);
```

禁止跨模块直接注入 `NotificationMapper`。

## 初始化

```powershell
mysql -u root -p123456 --default-character-set=utf8mb4 senzhi_db < sql/m5_community_notification.sql
mysql -u root -p123456 --default-character-set=utf8mb4 senzhi_db < sql/data/05_community_notify_seed.sql
```

初始化脚本包含 10 篇覆盖 5 种状态的社区帖子、评论、点赞、举报、
审核记录和站内通知。
