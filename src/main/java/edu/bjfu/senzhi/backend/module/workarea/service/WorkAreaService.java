package edu.bjfu.senzhi.backend.module.workarea.service;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessScope;
import edu.bjfu.senzhi.backend.module.workarea.dto.WorkAreaQuery;
import edu.bjfu.senzhi.backend.module.workarea.dto.WorkAreaSaveRequest;
import edu.bjfu.senzhi.backend.module.workarea.vo.WorkAreaVO;

import java.util.List;

public interface WorkAreaService {
    PageResult<WorkAreaVO> page(WorkAreaQuery query, OrgAccessScope scope);
    WorkAreaVO detail(Long id, OrgAccessScope scope);
    Long create(WorkAreaSaveRequest request, OrgAccessScope scope);
    void update(Long id, WorkAreaSaveRequest request, OrgAccessScope scope);
    void delete(Long id, OrgAccessScope scope);
    BatchDeleteResult batchDelete(List<Long> ids, OrgAccessScope scope);
}
