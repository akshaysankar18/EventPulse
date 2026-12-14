package com.eventpulse.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 120)
    String fullName,

    @Size(max = 150)
    String organization,

    @Size(max = 40)
    String phone,

    @Size(max = 500)
    String bio
) {}
