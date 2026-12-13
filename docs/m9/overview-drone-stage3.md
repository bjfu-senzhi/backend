# M9 Overview 第三阶段：无人机样本关联

替换 OverviewMapper.xml 及 M9_Overview_OpenAPI.json，新增本文档。基于第二阶段修复版本，不修改 Java 类、接口路径、数据库结构或其他模块。

- 通过 field_drone_sortie.media_sample_ids 精确匹配 bio_species_sample.id，使用 DISTINCT 去重。忽略逻辑删除的架次、任务、样本、文件和无效物种（待鉴定保留）。
- 单位使用架次 unit_id；区域优先架次 zone_id，再使用任务 zone_id、work_area_id；父区包含直属子区。保留原有观察关联规则，观察或架次任一符合地理范围即可。样本仍按 created_at 和物种类别过滤，不按架次日期或状态筛选；与原有观察统计口径一致。架次没有物种ID，不把架次直接算成物种或观察。
- summary.droneSampleTotal 为 sampleTotal 的子集；speciesSampleStats[].droneSampleCount 按物种（含待鉴定）统计；样本下钻 records[].droneLinked 为 0/1。同一样本多架次、或同时被观察和架次引用，不增加总样本数。
- 依赖原有 M8 field_drone_sortie 表，若不存在先使用 M8 正式建表脚本，不重新导入整套种子数据。
- 原始种子中 8002 和 8003 均引用样本 3004（待鉴定 IMAGE），北区 3021 / 父区 302 / 单位 101 下预期只算一次，实际结果以当前数据库为准。
- 离线使用项目 MyBatis 依赖解析 XML 并生成动态 SQL；真实 MySQL 与 Tomcat 测试由本地完成。
