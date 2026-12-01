# 公共文件存储与受控访问模块（`module/file/`）

- **归属模块**：M1（组长 / `feature-auth-core`）
- **负责数据表（独享写入）**：`sys_file`、`sys_file_relation`
- **对应 Mapper XML 目录**：`src/main/resources/mapper/file/`

## 核心职责

- 统一文件上传服务：校验文件扩展名、MIME 类型与大小上限，生成服务端安全重命名路径。
- 文件业务关联与受控下载/预览：按角色与业务归属校验访问权限，避免未授权越权访问敏感文件。
- **协作约定**：对外提供 `FileService` 供物种、识图/知音、社区、专家、现场采集等模块调用，禁止其他模块直接注入本模块 Mapper。
