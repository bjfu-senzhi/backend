package edu.bjfu.senzhi.backend.module.export.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public enum FieldDataset {
    TASKS("id:任务ID taskNo:任务编号 name:任务名称 areaId:作业区ID zoneId:分区ID executionType:执行方式 startAt:计划开始 executorId:执行人 status:任务阶段 version:快照版本"),
    SITES("id:点位ID taskId:任务ID name:点位 seqNo:顺序 lng:计划经度 lat:计划纬度 coordinateSystem:坐标系 source:位置来源 requiredFlag:必到 radiusM:到达半径米 minPhotos:所需照片 images:有效照片 arrival:到达核验 complete:点位完成"),
    GPS("id:定位ID taskId:任务ID siteId:点位ID executorId:执行人 locateTime:定位时间 lng:原始经度 lat:原始纬度 correctedLng:修正经度 correctedLat:修正纬度 coordinateSystem:坐标系 source:位置来源 accuracy:精度米 result:核验结果 exceptionStatus:例外处理 reason:补位原因 decisionReason:处理意见"),
    OBSERVATIONS("id:观察ID taskId:任务ID siteId:点位ID executorId:记录人 observedAt:观察时间 speciesId:物种ID species:暂定物种 quantity:数量 habitat:生境 lng:记录经度 lat:记录纬度 coordinateSystem:坐标系 source:位置来源 status:观察状态 expertConclusion:专家复核 remark:现场说明"),
    SAMPLES("id:样本ID taskId:任务ID fileId:文件ID sampleType:样本类型 speciesId:物种ID identifyTaskId:识别任务ID candidate:首选识别结果"),
    SORTIES("id:架次ID taskId:任务ID sortieNo:架次编号 version:计划版本 startAt:开始时间 endAt:结束时间 imageIds:影像文件ID summary:现场总结 anomaly:异常说明 status:架次状态 complete:材料齐全"),
    ACCEPTANCES("id:验收ID taskId:任务ID version:计划版本 status:验收状态 submitterId:提交人 submittedAt:提交时间 reviewerId:验收人 reviewedAt:验收时间 opinion:意见 prevId:上次验收ID");

    private final Map<String, String> columns;

    FieldDataset(String definition) {
        Map<String, String> ordered = new LinkedHashMap<>();
        for (String field : definition.split(" ")) {
            String[] parts = field.split(":", 2);
            ordered.put(parts[0], parts[1]);
        }
        columns = Collections.unmodifiableMap(ordered);
    }

    public Map<String, String> getColumns() { return columns; }
}
