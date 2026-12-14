package com.eventpulse.dto.response;

import java.time.Instant;

public record EventSessionResponse(
    Long id,
    Long eventId,
    String title,
    String description,
    String speakerName,
    Instant startTime,
    Instant endTime,
    String venue,
    String trackCategory
) {}
