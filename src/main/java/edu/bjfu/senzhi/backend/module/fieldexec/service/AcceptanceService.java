package edu.bjfu.senzhi.backend.module.fieldexec.service;

import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceQuery;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceReviewRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.AcceptanceSubmitRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.AcceptanceVO;

/** 成果验收服务。 */
public interface AcceptanceService {

    /** 提交验收：服务端核验必到点/材料完整性，满足才允许提交。 */
    AcceptanceVO submit(AcceptanceSubmitRequest request, Long submitterId);

    /** 管理者审核：通过或退回需补正；退回保留历史。 */
    AcceptanceVO review(Long id, AcceptanceReviewRequest request, Long reviewerId);

    void resolveException(long taskId, long id, AcceptanceReviewRequest request);

    PageResult<AcceptanceVO> page(AcceptanceQuery query);

    AcceptanceVO detail(Long id);
}
