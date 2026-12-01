# 野外任务多维统计与成果导出模块（`module/export/`）

- **归属模块**：M8（`feature-field-exec`）
- **负责数据表**：只读聚合查询 `field_task`、`field_survey_site`、`field_observation`、`field_gps_check_log`、`field_drone_sortie`、`field_task_acceptance` 等（受单位、区域与任务权限约束）
- **对应 Mapper XML 目录**：`src/main/resources/mapper/export/`

## 核心职责

- 按作业区、分区、执行方式、日期、人员及物种维度从数据库实时聚合统计任务进度、点位完成情况与样本数量（区域与分区分别计数，避免重复累加）。
- 导出野外任务、计划/实测点位、定位核验、样本及验收结果（如 CSV / Excel），导出坐标明确标注 **WGS84 坐标系与位置来源**（GPS 实测 / 地图选点 / 手工输入 / 测试模拟）。
- **协作约定**：严格校验单位数据隔离与超级管理员全域范围，禁止跨模块直接写入他人表。
