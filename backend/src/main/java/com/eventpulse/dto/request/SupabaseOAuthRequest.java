package com.eventpulse.dto.request;

import com.eventpulse.enums.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupabaseOAuthRequest(
    @NotBlank(message = "Supabase access token is required")
    String accessToken,

    UserRole role,

    @Size(max = 150)
    String organization
) {}
