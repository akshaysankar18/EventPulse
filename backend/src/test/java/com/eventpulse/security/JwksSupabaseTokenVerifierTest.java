package com.eventpulse.security;

import com.eventpulse.exception.UnauthorizedException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;
import java.util.Date;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JwksSupabaseTokenVerifierTest {

    @Test
    void verifiesValidEs256SupabaseJwtAndRejectsAnonRole() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC");
        kpg.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair kp = kpg.generateKeyPair();

        JwksSupabaseTokenVerifier verifier = new JwksSupabaseTokenVerifier(
            new ObjectMapper(),
            "https://example.supabase.co",
            "",
            "",
            ""
        );

        String validToken = Jwts.builder()
            .subject("user-uuid-123")
            .issuer("https://example.supabase.co/auth/v1")
            .claim("role", "authenticated")
            .claim("email", "TestUser@Gmail.com")
            .claim("user_metadata", Map.of("full_name", "Test User", "email_verified", true))
            .claim("app_metadata", Map.of("provider", "google"))
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + 60_000))
            .signWith(kp.getPrivate())
            .compact();

        SupabaseTokenClaims claims = verifier.verifyWithPublicKey(
            validToken,
            kp.getPublic(),
            "https://example.supabase.co/auth/v1"
        );

        assertEquals("testuser@gmail.com", claims.email());
        assertEquals("Test User", claims.fullName());
        assertTrue(claims.emailVerified());
        assertEquals("google", claims.provider());

        String anonToken = Jwts.builder()
            .subject("anon")
            .issuer("https://example.supabase.co/auth/v1")
            .claim("role", "anon")
            .claim("email", "anon@test.io")
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + 60_000))
            .signWith(kp.getPrivate())
            .compact();

        assertThrows(UnauthorizedException.class, () -> verifier.verifyWithPublicKey(
            anonToken,
            kp.getPublic(),
            "https://example.supabase.co/auth/v1"
        ));
    }
}
