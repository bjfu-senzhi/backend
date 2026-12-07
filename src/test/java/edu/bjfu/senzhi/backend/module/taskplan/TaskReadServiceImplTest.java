package edu.bjfu.senzhi.backend.module.taskplan;

import edu.bjfu.senzhi.backend.module.taskplan.mapper.TaskMapper;
import edu.bjfu.senzhi.backend.module.taskplan.service.impl.TaskReadServiceImpl;
import edu.bjfu.senzhi.backend.module.taskplan.vo.SurveySiteVO;
import edu.bjfu.senzhi.backend.module.taskplan.vo.TaskExecutionSnapshot;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskReadServiceImplTest {

    @Test
    void publishedSitesAreReadFromLockedSnapshotJson() {
        TaskExecutionSnapshot snapshot = new TaskExecutionSnapshot();
        snapshot.setTaskId(401L);
        snapshot.setSnapshotVersion("V1");
        snapshot.setPlanJson("{\"taskId\":401,\"version\":\"V1\",\"sites\":["
                + "{\"id\":501,\"seqNo\":1,\"name\":\"入口\",\"required\":true,"
                + "\"radiusM\":50,\"minPhotoCount\":2},"
                + "{\"id\":504,\"seqNo\":2,\"name\":\"选做点\",\"required\":false,"
                + "\"radiusM\":50,\"minPhotoCount\":0}]}");
        TaskMapper mapper = mapperReturning(snapshot);
        TaskReadServiceImpl service = new TaskReadServiceImpl(mapper);

        List<SurveySiteVO> sites = service.listPublishedSites(401L);

        assertEquals(2, sites.size());
        assertEquals("入口", sites.get(0).getName());
        assertTrue(sites.get(0).getRequired());
        assertFalse(sites.get(1).getRequired());
        assertEquals(1L, service.countRequiredSites(401L));
    }

    private TaskMapper mapperReturning(TaskExecutionSnapshot snapshot) {
        return (TaskMapper) Proxy.newProxyInstance(
                TaskMapper.class.getClassLoader(),
                new Class<?>[]{TaskMapper.class},
                (proxy, method, args) -> {
                    if ("selectExecutionSnapshot".equals(method.getName())) {
                        return snapshot;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
    }
}
