package com.eventpulse.service;

import com.eventpulse.dto.response.NotificationResponse;
import com.eventpulse.entity.Event;
import com.eventpulse.entity.User;
import com.eventpulse.enums.NotificationType;
import java.util.List;

public interface NotificationService {
    void notifyUser(User user, Event event, String title, String message, NotificationType type);
    void notifyActiveEventParticipants(Event event, String title, String message, NotificationType type);
    List<NotificationResponse> getMyNotifications(Long userId);
    long getUnreadCount(Long userId);
    NotificationResponse markAsRead(Long userId, Long notificationId);
    void markAllAsRead(Long userId);
}
