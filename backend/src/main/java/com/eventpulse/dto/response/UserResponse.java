package com.eventpulse.dto.response;

import com.eventpulse.enums.UserRole;
import java.time.Instant;

public record UserResponse(
    Long id,
    String fullName,
    String email,
    UserRole role,
    String organization,
    String phone,
    String bio,
    Instant createdAt
) {}
