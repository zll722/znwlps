package com.logistics.service;

import com.logistics.entity.Notification;

import java.util.List;

public interface NotificationService {

    void sendOrderNotification(Long userId, Long orderId, String type, String content, String orderNo);

    void sendAlertToAdmins(String title, String content, Long relatedId);

    void sendSystemAnnouncement(String title, String content);

    List<Notification> listByUser(Long userId);

    void markRead(Long userId, Long notificationId);

    long countUnread(Long userId);
}
