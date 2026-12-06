package edu.bjfu.senzhi.backend.module.notification.mapper;

import edu.bjfu.senzhi.backend.module.notification.dto.NotificationQuery;
import edu.bjfu.senzhi.backend.module.notification.entity.Notification;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface NotificationMapper {
    int insert(Notification notification);
    Notification selectById(@Param("id") Long id);
    List<Notification> selectPage(@Param("q") NotificationQuery query, @Param("userId") Long userId);
    long countPage(@Param("q") NotificationQuery query, @Param("userId") Long userId);
    long countUnread(@Param("userId") Long userId);
    int markRead(@Param("id") Long id, @Param("userId") Long userId);
    int markReadBatch(@Param("ids") List<Long> ids, @Param("userId") Long userId);
    int markDeleted(@Param("id") Long id, @Param("userId") Long userId);
}
