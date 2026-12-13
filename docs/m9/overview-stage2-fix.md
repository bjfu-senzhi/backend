# M9 Overview 第二阶段修复

## 替换文件
- `src/main/java/edu/bjfu/senzhi/backend/module/overview/service/OverviewService.java`
- `src/main/resources/mapper/overview/OverviewMapper.xml`

保留原 Controller、DTO、Mapper 接口、VO，保持三个 HTTP 接口路径不变。不修改公共配置、数据库表或其他成员代码。

## 本次统计约定（需小组验收确认）
- ALL 包含未关联物种的观察和待鉴定样本；ANIMAL、PLANT 只包含已关联相应有效物种的记录。物种分类取分类树的界，不从暂定物种名称猜测。
- 无单位/区域条件时，物种卡片是当前有效物种目录存量，不按物种资料录入日期缩减；有地理条件时，仅统计所选范围内符合日期、类别条件的观察或样本所关联的有效物种。零样本物种仍保留。
- 观察按 observe_at 筛选，样本按 created_at 筛选，任务及计划点/样线按关联任务 created_at 筛选。日期包含结束日。区域及单位是当前有效存量，不按建立日期过滤；activeUserTotal 始终是全平台有效用户数。任务无结构化物种 ID，不根据 target_species 自由文本猜测类别，因此任务和计划点不随 bioType 改变。
- surveySiteTotal 保留为计划点及样线记录总数；surveyPointTotal 与 surveyLineTotal 分别按 field_survey_site.site_type=POINT/LINE 统计，不把任务计划路线 JSON 重复算作独立样线记录。
- 地图分区优先用观察 zone_id，其次任务 zone_id、work_area_id；父区包含直属子分区（项目模型为两级），因此父区和子区数字不可直接相加。全局按唯一记录及有效物种 ID 去重。
- 地理样本关联优先采用 bio_species_sample.observation_id，未填写时从有效观察的 media_sample_ids 查找；使用 EXISTS，避免同一样本被多条观察引用时重复计数。没有观察关联的样本仅参与全局查询。样本时间按其创建时间，不按关联观察时间；无人机架次专属样本关联尚未计入此口径。已关联无效/删除物种的样本不纳入有效样本统计。
- 原有 speciesSampleStats 补全，保留原 bioType 字段的中文界名；待鉴定使用 speciesId=0、bioType=UNKNOWN（虚拟编号，不对应真实物种）。下钻 GET /api/admin/overview/species/0/samples?bioType=ALL 可查询待鉴定样本。明细新增 fileId，但不返回文件存储路径。
- 仅超级管理员可查看精确位置。公开首页位置脱敏不属于本补丁。

## 回归验证建议
先保留原代码备份，替换以上两个文件，执行 mvn clean package -DskipTests，再重新部署为 senzhi.war。注意重启后需要重新登录。

原日期范围 2026-01-01 至 2026-12-13 下，按此前实测与种子脚本推算：
- ALL：31 种、22 观察、40 样本；待鉴定观察 9、样本 4；speciesSampleStats 共 32 行（31 个物种 + 待鉴定）。
- ANIMAL：15 种、9 观察、22 样本；plantSpecies=0。
- PLANT：16 种、4 观察、14 样本；animalSpecies=0。
- A 单位：21 条观察，样本按有效观察关联去重后统计；南区（3022）地图观察数、物种数、样本数均预计 1，样本 ID 3012。
- 荷花 26 的 IMAGE 下钻应包含 3012；待鉴定分组下钻预计 4 条，IMAGE 和 AUDIO 各 2 条。

## 已进行的离线检查
- 使用此前上传的 backend_latest.zip 中项目公共类及依赖，对当前 Overview 全部 Java 源码执行 javac --release 8，成功。
- 使用项目实际依赖 MyBatis 3.5.16 解析新 XML、生成 216 次动态 SQL（12 个 statement × 18 种分类/范围/下钻组合），成功。
- 未连接用户 MySQL，未执行 SQL 或完整 Maven/Tomcat/Apifox 回归测试。预期数量须以真实返回及数据库核对为准。
