package edu.bjfu.senzhi.backend.module.fieldexec.service;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.ObservationCreateRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.ObservationQuery;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.ObservationVO;

/** 现场观察采集服务。 */
public interface ObservationService {

    /** 保存或提交观察记录；媒体经 M4 SampleWriteService 入库。 */
    Long save(ObservationCreateRequest request, Long executorId);

    PageResult<ObservationVO> page(ObservationQuery query, Long unitId, boolean admin);

    ObservationVO detail(Long id, Long unitId, boolean admin);

    /** 逻辑删除单条（仅本人或管理员）。 */
    void delete(Long id, Long executorId, boolean admin);

    BatchDeleteResult batchDelete(java.util.List<Long> ids, Long executorId, boolean admin);
}
