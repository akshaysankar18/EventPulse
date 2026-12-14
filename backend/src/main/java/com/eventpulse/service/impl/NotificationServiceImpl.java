package com.eventpulse.service.impl;

import com.eventpulse.dto.response.NotificationResponse;
import com.eventpulse.entity.Event;
import com.eventpulse.entity.Notification;
import com.eventpulse.entity.User;
import com.eventpulse.enums.NotificationType;
import com.eventpulse.enums.RegistrationStatus;
import com.eventpulse.exception.ForbiddenException;
import com.eventpulse.exception.ResourceNotFoundException;
import com.eventpulse.repository.NotificationRepository;
import com.eventpulse.repository.RegistrationRepository;
import com.eventpulse.repository.UserRepository;
import com.eventpulse.service.NotificationService;
import com.eventpulse.util.EntityMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final RegistrationRepository registrationRepository;
    private final UserRepository userRepository;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   RegistrationRepository registrationRepository,
                                   UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.registrationRepository = registrationRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void notifyUser(User user, Event event, String title, String message, NotificationType type) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setEvent(event);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void notifyActiveEventParticipants(Event event, String title, String message, NotificationType type) {
        List<Long> userIds = registrationRepository.findDistinctUserIdsByEventIdAndStatusIn(
            event.getId(),
            List.of(RegistrationStatus.REGISTERED, RegistrationStatus.WAITLISTED)
        );
        if (userIds.isEmpty()) {
            return;
        }
        List<User> users = userRepository.findAllById(userIds);
        List<Notification> batch = users.stream().map(u -> {
            Notification n = new Notification();
            n.setUser(u);
            n.setEvent(event);
            n.setTitle(title);
            n.setMessage(message);
            n.setType(type);
            n.setRead(false);
            return n;
        }).toList();
        notificationRepository.saveAll(batch);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(Long userId) {
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId)
            .stream()
            .map(EntityMapper::toNotificationResponse)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!notification.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You do not have access to this notification.");
        }
        notification.setRead(true);
        return EntityMapper.toNotificationResponse(notificationRepository.save(notification));
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId);
        list.stream().filter(n -> !n.isRead()).forEach(n -> n.setRead(true));
        notificationRepository.saveAll(list);
    }
}
