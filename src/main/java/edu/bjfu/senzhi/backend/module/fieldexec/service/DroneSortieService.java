package edu.bjfu.senzhi.backend.module.fieldexec.service;

import edu.bjfu.senzhi.backend.module.fieldexec.dto.DroneSortieRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.entity.DroneSortie;

import java.util.List;

/** 无人机架次服务（加分项）。 */
public interface DroneSortieService {

    Long save(DroneSortieRequest request, Long executorId);

    List<DroneSortie> listByTask(Long taskId, Long unitId, boolean admin);
}
