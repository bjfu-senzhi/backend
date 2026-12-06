package edu.bjfu.senzhi.backend.module.notification.service.impl;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.notification.dto.NotificationQuery;
import edu.bjfu.senzhi.backend.module.notification.entity.Notification;
import edu.bjfu.senzhi.backend.module.notification.mapper.NotificationMapper;
import edu.bjfu.senzhi.backend.module.notification.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {
    private final NotificationMapper notificationMapper;

    public NotificationServiceImpl(NotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long send(Long recipientId, String type, String title, String content,
                     String bizType, Long bizId, String linkUrl) {
        if (recipientId == null || recipientId <= 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "通知接收人不能为空");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "通知标题不能为空");
        }
        Notification notification = new Notification();
        notification.setRecipientId(recipientId);
        notification.setType(type == null || type.trim().isEmpty() ? "SYSTEM" : type.trim());
        notification.setTitle(trimTo(title, 200, "通知标题"));
        notification.setContent(trimTo(content, 1000, "通知内容"));
        notification.setBizType(bizType);
        notification.setBizId(bizId);
        notification.setLinkUrl(trimToNullable(linkUrl, 500, "通知链接"));
        notification.setIsRead(0);
        notificationMapper.insert(notification);
        return notification.getId();
    }

    @Override
    public PageResult<Notification> page(Long userId, NotificationQuery query) {
        NotificationQuery safeQuery = query == null ? new NotificationQuery() : query;
        long total = notificationMapper.countPage(safeQuery, userId);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L,
                    safeQuery.getSafePage(), safeQuery.getSafePageSize());
        }
        int page = safeQuery.resolveValidPage(total);
        safeQuery.setPage(page);
        List<Notification> records = notificationMapper.selectPage(safeQuery, userId);
        return PageResult.of(records, total, page, safeQuery.getSafePageSize());
    }

    @Override
    public long unreadCount(Long userId) {
        return notificationMapper.countUnread(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long userId, Long notificationId) {
        if (notificationMapper.markRead(notificationId, userId) == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "通知不存在或无权操作");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markReadBatch(Long userId, List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请至少选择一条通知");
        }
        return notificationMapper.markReadBatch(ids, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchDeleteResult deleteBatch(Long userId, List<Long> ids) {
        BatchDeleteResult result = new BatchDeleteResult();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        for (Long id : ids) {
            Notification notification = notificationMapper.selectById(id);
            if (notification == null || !userId.equals(notification.getRecipientId())) {
                result.addFailure(id, null, "通知不存在或无权删除");
            } else if (notificationMapper.markDeleted(id, userId) > 0) {
                result.addSuccess();
            } else {
                result.addFailure(id, notification.getTitle(), "通知已被删除");
            }
        }
        return result;
    }

    private String trimTo(String value, int max, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, label + "不能为空");
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new BizException(ErrorCode.BAD_REQUEST, label + "不能超过 " + max + " 个字符");
        }
        return trimmed;
    }

    private String trimToNullable(String value, int max, String label) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return trimTo(value, max, label);
    }
}
