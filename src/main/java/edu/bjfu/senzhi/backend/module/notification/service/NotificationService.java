package edu.bjfu.senzhi.backend.module.notification.service;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.notification.dto.NotificationQuery;
import edu.bjfu.senzhi.backend.module.notification.entity.Notification;

import java.util.List;

/**
 * 全站统一站内通知服务。
 * 其他模块只能调用本接口，不得直接注入 NotificationMapper。
 */
public interface NotificationService {
    Long send(Long recipientId, String type, String title, String content,
              String bizType, Long bizId, String linkUrl);

    PageResult<Notification> page(Long userId, NotificationQuery query);

    long unreadCount(Long userId);

    void markRead(Long userId, Long notificationId);

    int markReadBatch(Long userId, List<Long> ids);

    BatchDeleteResult deleteBatch(Long userId, List<Long> ids);
}
