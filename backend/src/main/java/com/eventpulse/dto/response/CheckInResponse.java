package com.eventpulse.dto.response;

import com.eventpulse.enums.RegistrationType;
import java.time.Instant;

public record CheckInResponse(
    boolean valid,
    boolean alreadyCheckedIn,
    String message,
    String ticketCode,
    Long eventId,
    String eventName,
    String attendeeName,
    String attendeeEmail,
    RegistrationType registrationType,
    String teamName,
    Instant checkedInAt,
    long totalConfirmedAttendees,
    long totalCheckedInAttendees
) {}
