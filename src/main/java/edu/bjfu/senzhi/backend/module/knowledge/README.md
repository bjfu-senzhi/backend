# 知识实体与关系图谱模块（`module/knowledge/`）

- **归属模块**：M3（`feature-kg-qa`）
- **负责数据表（独享写入）**：`kg_entity`、`kg_relation`
- **对应 Mapper XML 目录**：`src/main/resources/mapper/knowledge/`

## 核心职责

- 知识实体与三元组关系管理：维护物种与分类、生境、食物、观察记录等实体的三元组关系，支持审核与受控批量删除。
- 知识关系图谱查询：基于关系数据库动态生成图谱节点与边数据（禁止静态写死图），支持点击生境或观察节点联动跳转。
- **协作约定**：物种实体编号须通过 `SpeciesReadService` 校验关联真实 `species_id`，禁止跨模块注入 Mapper。
