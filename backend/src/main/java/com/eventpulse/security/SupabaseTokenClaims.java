package com.eventpulse.security;

public record SupabaseTokenClaims(
    String subject,
    String email,
    boolean emailVerified,
    String fullName,
    String provider
) {}
