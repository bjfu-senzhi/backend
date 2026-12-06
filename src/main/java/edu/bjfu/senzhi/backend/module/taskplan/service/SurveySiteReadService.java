package edu.bjfu.senzhi.backend.module.taskplan.service;

import edu.bjfu.senzhi.backend.module.taskplan.vo.SurveySiteVO;

import java.util.List;

/** M8 读取已发布任务计划点的公共接口。 */
public interface SurveySiteReadService {
    List<SurveySiteVO> listPublishedSites(Long taskId);

    long countRequiredSites(Long taskId);
}
