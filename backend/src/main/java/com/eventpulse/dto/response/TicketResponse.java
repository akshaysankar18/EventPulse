package com.eventpulse.dto.response;

import com.eventpulse.enums.EventMode;
import com.eventpulse.enums.RegistrationType;
import java.time.Instant;

public record TicketResponse(
    Long attendeeId,
    Long registrationId,
    Long eventId,
    String eventName,
    String eventSlug,
    Instant eventStartDateTime,
    Instant eventEndDateTime,
    String eventVenue,
    EventMode eventMode,
    String attendeeName,
    String attendeeEmail,
    String ticketCode,
    String qrDataUri,
    RegistrationType registrationType,
    String teamName,
    boolean checkedIn,
    Instant checkedInAt
) {}
