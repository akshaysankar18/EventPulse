package com.eventpulse.dto.response;

import com.eventpulse.enums.CancellationSource;
import com.eventpulse.enums.RefundStatus;
import com.eventpulse.enums.RegistrationStatus;
import com.eventpulse.enums.RegistrationType;
import java.time.Instant;
import java.util.List;

public record RegistrationResponse(
    Long id,
    Long eventId,
    String eventName,
    String eventSlug,
    Instant eventStartDateTime,
    Instant eventEndDateTime,
    String eventVenue,
    String eventCategory,
    boolean eventPaid,
    String eventStatus,
    String eventCancellationReason,
    Long userId,
    String captainName,
    String captainEmail,
    RegistrationType registrationType,
    String teamName,
    RegistrationStatus status,
    CancellationSource cancellationSource,
    Instant cancelledAt,
    RefundStatus refundStatus,
    Long refundAmountPaise,
    String refundCurrency,
    String refundReference,
    String refundReason,
    Instant refundRequestedAt,
    Instant refundUpdatedAt,
    Integer waitlistPosition,
    int seatCount,
    List<AttendeeResponse> attendees,
    Instant createdAt,
    Instant updatedAt
) {
    public record AttendeeResponse(
        Long id,
        String fullName,
        String email,
        String ticketCode,
        Instant checkedInAt
    ) {}
}
