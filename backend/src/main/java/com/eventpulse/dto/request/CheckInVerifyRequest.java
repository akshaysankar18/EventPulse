package com.eventpulse.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CheckInVerifyRequest(
    @NotBlank(message = "Ticket code is required")
    String ticketCode,
    Long eventId
) {}
