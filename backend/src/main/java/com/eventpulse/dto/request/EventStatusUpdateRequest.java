package com.eventpulse.dto.request;

import com.eventpulse.enums.EventStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EventStatusUpdateRequest(
    @NotNull(message = "Status is required")
    EventStatus status,

    @Size(max = 1000)
    String cancellationReason
) {}
