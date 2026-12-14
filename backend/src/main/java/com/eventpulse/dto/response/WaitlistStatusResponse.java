package com.eventpulse.dto.response;

import com.eventpulse.enums.RegistrationStatus;
import java.time.Instant;

public record WaitlistStatusResponse(
    Long eventId,
    String eventName,
    long maxParticipants,
    long confirmedSeats,
    long availableSeats,
    long totalWaitlistedEntries,
    long totalWaitlistedSeats,
    boolean userOnWaitlist,
    RegistrationStatus userRegistrationStatus,
    Integer waitlistPosition,
    String promotionPolicy
) {}
