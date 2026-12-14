package com.eventpulse.dto.response;

import com.eventpulse.enums.NotificationType;
import java.time.Instant;

public record NotificationResponse(
    Long id,
    Long eventId,
    String title,
    String message,
    NotificationType type,
    boolean read,
    Instant createdAt
) {}
