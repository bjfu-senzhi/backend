# 生物分类树与物种图鉴模块（`module/species/`）

- **归属模块**：M2（`feature-species`）
- **负责数据表（独享写入）**：`bio_taxon`、`bio_species`、`bio_species_favorite`、`bio_species_revision`
- **对应 Mapper XML 目录**：`src/main/resources/mapper/species/`

## 核心职责

- **7 级生物分类树**（界—门—纲—目—科—属—种）：多级展开、关键词定位并展开祖先路径、下级物种实时计数、防成环校验、有子节点或关联物种时拒绝删除。
- **物种档案图鉴**：物种 CRUD、关键词/条件筛选、服务端分页、受控逻辑批量删除（返成功/失败数及原因）与物种详情聚合查询。
- **物种收藏与资料修订**：登录用户物种收藏（用户+物种唯一约束）；专家提交物种资料修改建议，经管理员审核后更新公开版本。
- **协作约定**：对外提供 `SpeciesReadService`，禁止其他模块直接注入本模块 Mapper。
