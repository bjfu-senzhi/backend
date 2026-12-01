# MyBatis 映射文件总目录（`resources/mapper/`）

本目录按业务模块拆分为 17 个子目录，存放各模块的 `*Mapper.xml` SQL 映射文件（当前暂未生成 XML 文件）。

## 使用约定

- 每位成员**仅在自己负责模块对应的子目录下**编写 `*Mapper.xml`，避免多人改动同一 XML 目录产生冲突。
- 每个映射文件的 `namespace` 须严格对应 `edu.bjfu.senzhi.backend.module.<模块名>.mapper.*Mapper`。
- 涉及历史关联数据的删除必须编写逻辑删除或关联校验 SQL，**禁止物理级联删除**。
