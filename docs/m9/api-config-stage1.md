# M9 API Config 后端初版

- 复用 sys_api_config，无需新建表。仅超级管理员访问；沿用 M1 Session。
- 接口类型暂定 IDENTIFY（识图）、AUDIO（知音）、QA（知道）；配置模式 MOCK/REAL，enabled 为0/1；超时100—120000毫秒，默认10000。
- 接口地址如填写须使用 HTTPS 且不含用户信息、查询参数或片段；启用 REAL 时要求 URL、模型及密钥。保存配置不会发起网络请求。
- AES-GCM 随机12字节 IV，密文以 v1:IV:密文 格式保存。主密钥 SENZHI_API_CONFIG_KEY 是16或32字节随机数的 Base64，存于服务端环境变量；部署后须安全保存，不可重新生成覆盖原值。不得把主密钥写入仓库。列表与详情仅返回 hasApiKey，不返回明文或密文。修改时省略 apiKey 或传空字符串保留原密钥；clearApiKey=true 清除密钥（启用 REAL 时不允许无密钥）。
- 复用 @AuditLog 记录配置新增、修改及删除的结果，不记录请求体；现有切面不能从新增返回值提取 bizId，因此新增审计的 bizId 可能为空。删除采用逻辑删除。
- M3/M4 现有模拟执行代码尚未接入配置；本阶段不声称 REAL 已调用成功。后续实际调用前还需落实服务端配置读取、目标地址安全检查、调用结果日志与鉴权。

| 方法 | 路径 | 用途 |
|---|---|---|
| GET | /api/admin/api-configs | 分页列表，apiType、enabled、page、pageSize |
| GET | /api/admin/api-configs/{id} | 详情 |
| POST | /api/admin/api-configs | 新增 |
| PUT | /api/admin/api-configs/{id} | 修改及启停 |
| DELETE | /api/admin/api-configs/{id} | 逻辑删除 |

离线验证：Java 8 兼容编译；MyBatis 六个映射解析、密钥保留/清除动态SQL检查；AES加解密、随机IV、篡改拒绝及JSON密文排除检查通过。未运行本地MySQL及Tomcat业务联调。
