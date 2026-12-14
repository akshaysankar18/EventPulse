package com.eventpulse.dto.response;

import java.time.Instant;

public record AnnouncementResponse(
    Long id,
    Long eventId,
    String eventName,
    String title,
    String message,
    boolean published,
    Instant publishedAt,
    Instant createdAt
) {}
