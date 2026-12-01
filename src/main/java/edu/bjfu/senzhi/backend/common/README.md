# 公共基础组件包（`common/`）

- **归属模块**：M1（组长 / `feature-auth-core`）冻结维护
- **目录用途**：存放全系统共用的基础数据结构与公共常量，避免各模块重复造轮子（当前暂未编写 Java 代码）。

## 规划内容

- 统一响应封装 `Result`
- 统一服务端分页结构 `PageResult`
- 统一批量删除回执 `BatchDeleteResult`（含 `successCount`、`failCount` 及失败明细原因）
- 统一业务异常 `BizException`
- 6 类角色枚举（游客、注册用户、专家、作业人员、单位管理者、系统/超级管理员）与公共状态枚举、坐标校验等基础工具类
