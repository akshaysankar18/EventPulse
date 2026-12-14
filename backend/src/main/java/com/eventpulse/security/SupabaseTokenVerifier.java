package com.eventpulse.security;

public interface SupabaseTokenVerifier {
    SupabaseTokenClaims verify(String accessToken);
}
