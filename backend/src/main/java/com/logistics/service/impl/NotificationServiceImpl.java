package com.logistics.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.logistics.entity.Notification;
import com.logistics.entity.User;
import com.logistics.mapper.NotificationMapper;
import com.logistics.mapper.UserMapper;
import com.logistics.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationMapper notificationMapper;
    private final UserMapper userMapper;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void sendOrderNotification(Long userId, Long orderId, String type,
                                       String content, String orderNo) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTitle("订单" + type + " - " + orderNo);
        notification.setContent(content);
        notification.setType(0);
        notification.setRelatedId(orderId);
        notification.setIsRead(0);
        notificationMapper.insert(notification);

        try {
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(userId), "/queue/notify", notification);
        } catch (Exception e) {
            log.warn("WebSocket推送失败: {}", e.getMessage());
        }
    }

    @Override
    public void sendAlertToAdmins(String title, String content, Long relatedId) {
        List<User> admins = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getRole, 0).eq(User::getStatus, 1));
        for (User admin : admins) {
            Notification n = new Notification();
            n.setUserId(admin.getId());
            n.setTitle(title);
            n.setContent(content);
            n.setType(1);
            n.setRelatedId(relatedId);
            n.setIsRead(0);
            notificationMapper.insert(n);
        }
        try {
            messagingTemplate.convertAndSend("/topic/admin/alert",
                    java.util.Map.of("title", title, "content", content, "relatedId", relatedId));
        } catch (Exception e) {
            log.warn("WebSocket广播失败: {}", e.getMessage());
        }
    }

    @Override
    public void sendSystemAnnouncement(String title, String content) {
        List<User> users = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getStatus, 1));
        for (User user : users) {
            Notification n = new Notification();
            n.setUserId(user.getId());
            n.setTitle(title);
            n.setContent(content);
            n.setType(2);
            n.setIsRead(0);
            notificationMapper.insert(n);
        }
        try {
            messagingTemplate.convertAndSend("/topic/announcement",
                    java.util.Map.of("title", title, "content", content));
        } catch (Exception e) {
            log.warn("公告广播失败: {}", e.getMessage());
        }
    }

    @Override
    public List<Notification> listByUser(Long userId) {
        return notificationMapper.selectList(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .orderByDesc(Notification::getCreateTime));
    }

    @Override
    public void markRead(Long userId, Long notificationId) {
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getId, notificationId)
                .eq(Notification::getUserId, userId)
                .set(Notification::getIsRead, 1));
    }

    @Override
    public long countUnread(Long userId) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0));
    }
}
