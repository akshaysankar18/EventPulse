package com.eventpulse.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record EventSessionRequest(
    @NotBlank(message = "Session title is required")
    @Size(max = 160)
    String title,

    @Size(max = 1000)
    String description,

    @NotBlank(message = "Speaker name is required")
    @Size(max = 120)
    String speakerName,

    @NotNull(message = "Start time is required")
    Instant startTime,

    @NotNull(message = "End time is required")
    Instant endTime,

    @NotBlank(message = "Venue or room is required")
    @Size(max = 150)
    String venue,

    @Size(max = 100)
    String trackCategory
) {}
