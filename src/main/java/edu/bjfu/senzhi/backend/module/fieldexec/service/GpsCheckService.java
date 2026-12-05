package edu.bjfu.senzhi.backend.module.fieldexec.service;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.GpsCheckRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.GpsCheckVO;

/** GPS 到达核验服务。 */
public interface GpsCheckService {

    /** 上报一次定位并核验是否到达，返回核验结果。 */
    GpsCheckVO check(GpsCheckRequest request, Long executorId);

    /** 核验日志分页列表。 */
    PageResult<GpsCheckVO> page(PageQuery query, Long taskId, String checkResult,
                                Long executorId, Long unitId, boolean admin);

    /** 详情。 */
    GpsCheckVO detail(Long id, Long unitId, boolean admin);
}
