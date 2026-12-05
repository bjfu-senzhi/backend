package edu.bjfu.senzhi.backend.module.fieldexec.service.impl;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.DroneSortieRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.entity.DroneSortie;
import edu.bjfu.senzhi.backend.module.fieldexec.mapper.DroneSortieMapper;
import edu.bjfu.senzhi.backend.module.fieldexec.service.DroneSortieService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 无人机架次服务实现（加分项）。 */
@Service
public class DroneSortieServiceImpl implements DroneSortieService {

    private final DroneSortieMapper mapper;

    public DroneSortieServiceImpl(DroneSortieMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(DroneSortieRequest request, Long executorId) {
        if (request == null || request.getTaskId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "taskId 不能为空");
        }
        if (request.getSortieNo() == null || request.getSortieNo().trim().isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "架次编号不能为空");
        }
        if (request.getEndAt() != null && request.getStartAt() != null
                && request.getEndAt().isBefore(request.getStartAt())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "结束时间不能早于开始时间");
        }

        DroneSortie entity = new DroneSortie();
        entity.setTaskId(request.getTaskId());
        entity.setZoneId(request.getZoneId());
        entity.setPlanVersion(request.getPlanVersion());
        entity.setExecutorId(executorId);
        entity.setUnitId(request.getUnitId());
        entity.setSortieNo(request.getSortieNo().trim());
        entity.setStartAt(request.getStartAt());
        entity.setEndAt(request.getEndAt());
        entity.setAnomalyDesc(request.getAnomalyDesc());
        entity.setSummary(request.getSummary());
        if (request.getImageFileIds() != null) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < request.getImageFileIds().size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(request.getImageFileIds().get(i));
            }
            entity.setImageFileIds(sb.toString());
        }
        entity.setStatus(request.getStatus() == null ? "DRAFT" : request.getStatus());
        mapper.insert(entity);
        return entity.getId();
    }

    @Override
    public List<DroneSortie> listByTask(Long taskId, Long unitId, boolean admin) {
        return mapper.selectByTask(taskId, unitId, admin);
    }
}
