package com.eventpulse.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnnouncementRequest(
    @NotBlank(message = "Announcement title is required")
    @Size(max = 180)
    String title,

    @NotBlank(message = "Announcement message is required")
    @Size(max = 5000)
    String message,

    boolean published
) {}
