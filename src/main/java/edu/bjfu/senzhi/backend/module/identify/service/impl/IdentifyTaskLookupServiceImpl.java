package edu.bjfu.senzhi.backend.module.identify.service.impl;

import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyTaskSnapshot;
import edu.bjfu.senzhi.backend.module.identify.entity.IdentifyTask;
import edu.bjfu.senzhi.backend.module.identify.mapper.IdentifyTaskMapper;
import edu.bjfu.senzhi.backend.module.identify.service.IdentifyTaskLookupService;
import org.springframework.stereotype.Service;

/**
 * 识别任务只读查询实现：只做一次主键查询并裁剪字段，不触发任何状态流转。
 */
@Service
public class IdentifyTaskLookupServiceImpl implements IdentifyTaskLookupService {

    private final IdentifyTaskMapper taskMapper;

    public IdentifyTaskLookupServiceImpl(IdentifyTaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    @Override
    public IdentifyTaskSnapshot find(Long taskId) {
        if (taskId == null) {
            return null;
        }
        IdentifyTask task = taskMapper.selectById(taskId);
        if (task == null) {
            return null;
        }
        IdentifyTaskSnapshot snapshot = new IdentifyTaskSnapshot();
        snapshot.setId(task.getId());
        snapshot.setUserId(task.getUserId());
        snapshot.setIdentifyType(task.getIdentifyType());
        snapshot.setStatus(task.getStatus());
        return snapshot;
    }
}
