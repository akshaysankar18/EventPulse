package com.eventpulse.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record IndividualRegistrationRequest(
    @NotNull(message = "Event ID is required")
    Long eventId,

    @Size(max = 120)
    String attendeeName,

    @Email(message = "Please provide a valid email address")
    @Size(max = 180)
    String attendeeEmail,

    boolean joinWaitlist
) {}
