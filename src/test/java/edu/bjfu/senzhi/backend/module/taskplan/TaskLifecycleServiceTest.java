package edu.bjfu.senzhi.backend.module.taskplan;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.module.notification.dto.NotificationQuery;
import edu.bjfu.senzhi.backend.module.notification.entity.Notification;
import edu.bjfu.senzhi.backend.module.notification.service.NotificationService;
import edu.bjfu.senzhi.backend.module.org.entity.OrgMember;
import edu.bjfu.senzhi.backend.module.org.mapper.OrgMemberMapper;
import edu.bjfu.senzhi.backend.module.org.service.OrgAccessScope;
import edu.bjfu.senzhi.backend.module.taskplan.dto.TaskReassignRequest;
import edu.bjfu.senzhi.backend.module.taskplan.entity.FieldTask;
import edu.bjfu.senzhi.backend.module.taskplan.mapper.SurveySiteMapper;
import edu.bjfu.senzhi.backend.module.taskplan.mapper.TaskMapper;
import edu.bjfu.senzhi.backend.module.taskplan.service.impl.TaskPlanServiceImpl;
import edu.bjfu.senzhi.backend.module.taskplan.vo.TaskPlanVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskLifecycleServiceTest {
    private final List<String> transitions = new ArrayList<>();

    @BeforeEach
    void login() {
        AuthContext.set(new LoginUser(3L, "orgadmin", "test", Collections.singleton("ORG_ADMIN"),
                false, Collections.singleton(101L)));
    }

    @AfterEach
    void logout() { AuthContext.clear(); }

    @Test
    void reassignNotifiesPreviousAndNewExecutor() {
        CapturingNotification notifications = new CapturingNotification();
        TaskPlanServiceImpl service = service(task("PENDING_START", 4L), notifications);
        TaskReassignRequest request = new TaskReassignRequest();
        request.setExecutorId(6L);
        request.setReason("原执行人员临时无法到场");

        service.reassign(401L, request, scope());

        assertEquals(2, notifications.messages.size());
        assertTrue(notifications.messages.get(0).contains("重新分派"));
        assertTrue(notifications.messages.get(1).contains("收到新任务"));
        assertEquals(Collections.singletonList("PENDING_START>PENDING_ACCEPT"), transitions);
    }

    @Test
    void cancelRequiresReasonAndNotifiesExecutor() {
        CapturingNotification notifications = new CapturingNotification();
        TaskPlanServiceImpl service = service(task("PENDING_START", 4L), notifications);

        service.cancel(401L, "天气不适合野外作业", scope());

        assertEquals(1, notifications.messages.size());
        assertTrue(notifications.messages.get(0).contains("天气不适合"));
        assertEquals(Collections.singletonList("PENDING_START>CANCELLED"), transitions);
    }

    @Test
    void invalidLifecycleOperationsDoNotSendNotifications() {
        CapturingNotification notifications = new CapturingNotification();
        TaskPlanServiceImpl service = service(task("PENDING_START", 4L), notifications);
        TaskReassignRequest sameExecutor = new TaskReassignRequest();
        sameExecutor.setExecutorId(4L);
        sameExecutor.setReason("重复分派");

        assertThrows(BizException.class,
                () -> service.reassign(401L, sameExecutor, scope()));
        assertThrows(BizException.class,
                () -> service.cancel(401L, " ", scope()));
        assertTrue(notifications.messages.isEmpty());
        assertTrue(transitions.isEmpty());
    }

    private TaskPlanServiceImpl service(FieldTask task, NotificationService notifications) {
        TaskMapper taskMapper = (TaskMapper) Proxy.newProxyInstance(
                TaskMapper.class.getClassLoader(),
                new Class<?>[]{TaskMapper.class},
                (proxy, method, args) -> {
                    if ("selectById".equals(method.getName()) || "selectByIdForUpdate".equals(method.getName())) {
                        return task;
                    }
                    if ("reassign".equals(method.getName())
                            || "cancel".equals(method.getName())) {
                        return 1;
                    }
                    if ("selectDetail".equals(method.getName())) {
                        TaskPlanVO vo = new TaskPlanVO();
                        vo.setId(task.getId());
                        vo.setOrgId(task.getOrgId());
                        vo.setExecutorId(task.getExecutorId());
                        vo.setStatus("PENDING_ACCEPT");
                        return vo;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        OrgMemberMapper memberMapper = (OrgMemberMapper) Proxy.newProxyInstance(
                OrgMemberMapper.class.getClassLoader(),
                new Class<?>[]{OrgMemberMapper.class},
                (proxy, method, args) -> {
                    if ("selectActiveByOrgAndUser".equals(method.getName())) {
                        return new OrgMember();
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        SurveySiteMapper siteMapper = (SurveySiteMapper) Proxy.newProxyInstance(
                SurveySiteMapper.class.getClassLoader(),
                new Class<?>[]{SurveySiteMapper.class},
                (proxy, method, args) -> {
                    if ("selectVOsByTask".equals(method.getName())) {
                        return Collections.emptyList();
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        return new TaskPlanServiceImpl(taskMapper, siteMapper, null, null,
                memberMapper, notifications,
                (type, id, oldStatus, newStatus, role, sourceOrg, targetOrg, reason) ->
                        transitions.add(oldStatus + ">" + newStatus));
    }

    private FieldTask task(String status, Long executorId) {
        FieldTask task = new FieldTask();
        task.setId(401L);
        task.setTaskNo("A-T-001");
        task.setName("核心样区地面走查");
        task.setOrgId(101L);
        task.setExecutorId(executorId);
        task.setStatus(status);
        return task;
    }

    private OrgAccessScope scope() {
        return new OrgAccessScope(3L, false, true, false,
                new HashSet<Long>(Collections.singletonList(101L)),
                new HashSet<Long>(Collections.singletonList(101L)));
    }

    private static final class CapturingNotification implements NotificationService {
        private final List<String> messages = new ArrayList<String>();

        @Override
        public Long send(Long recipientId, String type, String title, String content,
                         String bizType, Long bizId, String linkUrl) {
            messages.add(title + "|" + content);
            return (long) messages.size();
        }

        @Override
        public PageResult<Notification> page(Long userId, NotificationQuery query) {
            throw new UnsupportedOperationException();
        }

        @Override
        public long unreadCount(Long userId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void markRead(Long userId, Long notificationId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int markReadBatch(Long userId, List<Long> ids) {
            throw new UnsupportedOperationException();
        }

        @Override
        public BatchDeleteResult deleteBatch(Long userId, List<Long> ids) {
            throw new UnsupportedOperationException();
        }
    }
}
