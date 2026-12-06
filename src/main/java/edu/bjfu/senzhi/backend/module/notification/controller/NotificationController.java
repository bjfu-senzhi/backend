package edu.bjfu.senzhi.backend.module.notification.controller;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.module.community.dto.IdsRequest;
import edu.bjfu.senzhi.backend.module.notification.dto.NotificationQuery;
import edu.bjfu.senzhi.backend.module.notification.entity.Notification;
import edu.bjfu.senzhi.backend.module.notification.service.NotificationService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequireLogin
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public Result<PageResult<Notification>> page(@Valid NotificationQuery query) {
        return Result.ok(notificationService.page(AuthContext.getCurrentUserId(), query));
    }

    @GetMapping("/unread-count")
    public Result<Map<String, Long>> unreadCount() {
        long count = notificationService.unreadCount(AuthContext.getCurrentUserId());
        return Result.ok(Collections.singletonMap("count", count));
    }

    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        notificationService.markRead(AuthContext.getCurrentUserId(), id);
        return Result.ok();
    }

    @PutMapping("/read-batch")
    public Result<Integer> markReadBatch(@Valid @RequestBody IdsRequest request) {
        return Result.ok(notificationService.markReadBatch(
                AuthContext.getCurrentUserId(), request.getIds()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        BatchDeleteResult result = notificationService.deleteBatch(
                AuthContext.getCurrentUserId(), Collections.singletonList(id));
        if (result.getFailCount() > 0) {
            throw new BizException(ErrorCode.NOT_FOUND,
                    result.getFailures().get(0).getReason());
        }
        return Result.ok();
    }

    @DeleteMapping("/batch")
    public Result<BatchDeleteResult> deleteBatch(@Valid @RequestBody IdsRequest request) {
        return Result.ok(notificationService.deleteBatch(
                AuthContext.getCurrentUserId(), request.getIds()));
    }
}
