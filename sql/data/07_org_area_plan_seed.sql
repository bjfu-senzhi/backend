-- M7 初始化数据：2 个单位、3 个作业区（含 2 个分区）、4 个任务、12 个计划点
USE `senzhi_db`;
SET NAMES utf8mb4;

INSERT INTO `org_organization` (`id`,`name`,`code`,`intro`,`status`) VALUES
(101,'北京林业大学测试单位A','BJFU-A','用于课程设计演示的单位A','ACTIVE'),
(102,'北京林业大学测试单位B','BJFU-B','用于单位数据隔离演示的单位B','ACTIVE')
ON DUPLICATE KEY UPDATE `name`=VALUES(`name`),`intro`=VALUES(`intro`),`status`=VALUES(`status`);

INSERT INTO `org_member` (`id`,`org_id`,`user_id`,`duty`,`status`) VALUES
(1011,101,3,'MANAGER','ACTIVE'),
(1012,101,4,'WORKER','ACTIVE'),
(1021,102,5,'MANAGER','ACTIVE'),
(1022,102,6,'WORKER','ACTIVE')
ON DUPLICATE KEY UPDATE `duty`=VALUES(`duty`),`status`=VALUES(`status`);

INSERT INTO `field_project`
(`id`,`org_id`,`name`,`leader_id`,`start_at`,`end_at`,`description`,`status`) VALUES
(201,101,'A单位生物多样性调查',3,'2026-12-01','2026-12-20','A单位山地样区调查','ACTIVE'),
(202,101,'A单位湿地监测项目',3,'2026-12-01','2026-12-31','A单位湿地监测','ACTIVE'),
(203,102,'B单位森林巡护项目',5,'2026-12-01','2026-12-20','B单位森林巡护','ACTIVE')
ON DUPLICATE KEY UPDATE
`name`=VALUES(`name`),`leader_id`=VALUES(`leader_id`),`start_at`=VALUES(`start_at`),
`end_at`=VALUES(`end_at`),`description`=VALUES(`description`),`status`=VALUES(`status`);

INSERT INTO `field_work_area`
(`id`,`org_id`,`project_id`,`parent_id`,`area_no`,`name`,`area_type`,`center_lng`,`center_lat`,
 `radius_m`,`boundary_json`,`leader_id`,`habitat`,`focus_species`,`admin_region`,`description`,`version`,`status`) VALUES
(301,101,201,NULL,'A-01','A单位核心样区','POLYGON',116.350000,40.000000,NULL,
 JSON_OBJECT('type','Polygon','coordinates',JSON_ARRAY(JSON_ARRAY(
  JSON_ARRAY(116.345000,39.995000),JSON_ARRAY(116.355000,39.995000),
  JSON_ARRAY(116.355000,40.005000),JSON_ARRAY(116.345000,40.005000),
  JSON_ARRAY(116.345000,39.995000)))),3,'山地针阔混交林','红松、斑羚','北京市海淀区','A单位核心调查区域',1,'ACTIVE'),
(302,101,201,NULL,'A-02','A单位分区样区','RECT',116.365000,40.010000,NULL,
 JSON_OBJECT('type','Polygon','coordinates',JSON_ARRAY(JSON_ARRAY(
  JSON_ARRAY(116.360000,40.005000),JSON_ARRAY(116.370000,40.005000),
  JSON_ARRAY(116.370000,40.015000),JSON_ARRAY(116.360000,40.015000),
  JSON_ARRAY(116.360000,40.005000)))),3,'次生林','黄檗、狍','北京市海淀区','含北区、南区两个分区',1,'ACTIVE'),
(3021,101,201,302,'A-02-N','A单位分区-北区','POLYGON',116.365000,40.012000,NULL,
 JSON_OBJECT('type','Polygon','coordinates',JSON_ARRAY(JSON_ARRAY(
  JSON_ARRAY(116.360000,40.010000),JSON_ARRAY(116.370000,40.010000),
  JSON_ARRAY(116.370000,40.015000),JSON_ARRAY(116.360000,40.015000),
  JSON_ARRAY(116.360000,40.010000)))),3,'山地灌丛','黄檗','北京市海淀区','无人机巡查分区',1,'ACTIVE'),
(3022,101,201,302,'A-02-S','A单位分区-南区','POLYGON',116.365000,40.007000,NULL,
 JSON_OBJECT('type','Polygon','coordinates',JSON_ARRAY(JSON_ARRAY(
  JSON_ARRAY(116.360000,40.005000),JSON_ARRAY(116.370000,40.005000),
  JSON_ARRAY(116.370000,40.010000),JSON_ARRAY(116.360000,40.010000),
  JSON_ARRAY(116.360000,40.005000)))),3,'溪谷湿地','中华秋沙鸭','北京市海淀区','地面复核分区',1,'ACTIVE'),
(303,102,203,NULL,'B-01','B单位森林巡护区','POLYGON',116.500000,40.200000,NULL,
 JSON_OBJECT('type','Polygon','coordinates',JSON_ARRAY(JSON_ARRAY(
  JSON_ARRAY(116.495000,40.195000),JSON_ARRAY(116.505000,40.195000),
  JSON_ARRAY(116.505000,40.205000),JSON_ARRAY(116.495000,40.205000),
  JSON_ARRAY(116.495000,40.195000)))),5,'森林','梅花鹿','北京市延庆区','B单位独立巡护范围',1,'ACTIVE')
ON DUPLICATE KEY UPDATE
`area_no`=VALUES(`area_no`),`name`=VALUES(`name`),`boundary_json`=VALUES(`boundary_json`),
`leader_id`=VALUES(`leader_id`),`habitat`=VALUES(`habitat`),`focus_species`=VALUES(`focus_species`),
`version`=VALUES(`version`),`status`=VALUES(`status`);

INSERT INTO `field_task`
(`id`,`task_no`,`project_id`,`org_id`,`work_area_id`,`zone_id`,`name`,`execution_type`,
 `target_species`,`objective`,`priority`,`leader_id`,`executor_id`,`start_at`,`end_at`,
 `material_requirement`,`task_boundary_json`,`survey_area_json`,`takeoff_lng`,`takeoff_lat`,
 `planned_route_json`,`image_requirement`,`status`,`snapshot_version`,`plan_json`,`published_by`,`published_at`) VALUES
(401,'A-T-001',201,101,301,NULL,'核心样区地面走查','GROUND','红松、待鉴定',
 '完成核心区五点地面调查','HIGH',3,4,'2026-12-08 08:00:00','2026-12-08 18:00:00',
 '每点至少1张现场照片，并记录生境',NULL,NULL,NULL,NULL,NULL,NULL,'PENDING_START','V1',
 JSON_OBJECT('taskId',401,'version','V1','executionType','GROUND'),3,'2026-12-05 10:00:00'),
(402,'A-T-002',201,101,302,3021,'北区分区无人机巡查','UAV','黄檗',
 '完成北区无人机普查并回传原始影像','NORMAL',3,4,'2026-12-09 08:00:00','2026-12-09 12:00:00',
 '原始影像不得覆盖，提交飞行总结',NULL,
 JSON_OBJECT('type','Polygon','coordinates',JSON_ARRAY(JSON_ARRAY(
  JSON_ARRAY(116.361000,40.011000),JSON_ARRAY(116.369000,40.011000),
  JSON_ARRAY(116.369000,40.014000),JSON_ARRAY(116.361000,40.014000),
  JSON_ARRAY(116.361000,40.011000)))),
 116.362000,40.011000,
 JSON_OBJECT('type','LineString','coordinates',JSON_ARRAY(
  JSON_ARRAY(116.362000,40.012000),JSON_ARRAY(116.366000,40.012500),
  JSON_ARRAY(116.368000,40.013500))),
 '航向正北，重叠率不低于70%','DRAFT',NULL,NULL,NULL,NULL),
(403,'A-T-003',202,101,302,3022,'南区地面复核','GROUND','中华秋沙鸭',
 '复核溪谷湿地区域','URGENT',3,4,'2026-12-10 08:00:00','2026-12-10 18:00:00',
 '每点至少1张照片',NULL,NULL,NULL,NULL,NULL,NULL,'IN_PROGRESS','V1',
 JSON_OBJECT('taskId',403,'version','V1','executionType','GROUND'),3,'2026-12-05 10:10:00'),
(404,'B-T-001',203,102,303,NULL,'B单位森林巡护','GROUND','梅花鹿',
 '完成B单位森林巡护点检查','NORMAL',5,6,'2026-12-11 08:00:00','2026-12-11 18:00:00',
 '记录足迹与影像',NULL,NULL,NULL,NULL,NULL,NULL,'COMPLETED','V1',
 JSON_OBJECT('taskId',404,'version','V1','executionType','GROUND'),5,'2026-12-05 10:20:00')
ON DUPLICATE KEY UPDATE
`task_no`=VALUES(`task_no`),`name`=VALUES(`name`),`status`=VALUES(`status`),
`snapshot_version`=VALUES(`snapshot_version`),`plan_json`=VALUES(`plan_json`);

INSERT INTO `field_survey_site`
(`id`,`task_id`,`seq_no`,`name`,`site_type`,`lng`,`lat`,`line_json`,`required_flag`,
 `radius_m`,`min_photo_count`,`habitat`,`description`) VALUES
(501,401,1,'核心区入口','POINT',116.346000,39.996000,NULL,1,50,2,'林缘','核对入口人为干扰'),
(502,401,2,'核心区溪流','POINT',116.348000,39.999000,NULL,1,50,2,'溪流','记录水体周边物种'),
(503,401,3,'核心区北坡','POINT',116.352000,40.003000,NULL,1,80,1,'北坡林地','检查重点植物'),
(504,401,4,'核心区南坡','POINT',116.351000,39.997000,NULL,0,50,0,'南坡','选做复核点'),
(505,401,5,'核心区东界','POINT',116.354000,40.001000,NULL,1,50,1,'林缘','检查边界标识'),
(506,402,1,'北区起降点','POINT',116.362000,40.011000,NULL,1,30,1,'灌丛','无人机起降与影像检查'),
(507,402,2,'北区样线终点','POINT',116.368000,40.014000,NULL,1,50,2,'灌丛','样线终点画面核对'),
(508,403,1,'南区西入口','POINT',116.362000,40.007000,NULL,1,50,1,'溪谷','进入湿地区域'),
(509,403,2,'南区中心点','POINT',116.365000,40.007500,NULL,1,50,1,'湿地','记录水鸟活动'),
(510,403,3,'南区东界','POINT',116.368000,40.008000,NULL,1,50,1,'湿生灌丛','检查东侧边界'),
(511,404,1,'森林巡护起点','POINT',116.497000,40.197000,NULL,1,50,1,'森林','记录起点影像'),
(512,404,2,'森林巡护终点','POINT',116.503000,40.203000,NULL,1,50,1,'森林','记录终点影像')
ON DUPLICATE KEY UPDATE
`name`=VALUES(`name`),`lng`=VALUES(`lng`),`lat`=VALUES(`lat`),`line_json`=VALUES(`line_json`),
`required_flag`=VALUES(`required_flag`),`radius_m`=VALUES(`radius_m`),
`min_photo_count`=VALUES(`min_photo_count`),`habitat`=VALUES(`habitat`),`description`=VALUES(`description`);
