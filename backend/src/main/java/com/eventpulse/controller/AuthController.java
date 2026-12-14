package com.eventpulse.controller;

import com.eventpulse.dto.request.LoginRequest;
import com.eventpulse.dto.request.RegisterRequest;
import com.eventpulse.dto.request.SupabaseOAuthRequest;
import com.eventpulse.dto.request.UpdateProfileRequest;
import com.eventpulse.dto.response.AuthResponse;
import com.eventpulse.dto.response.UserResponse;
import com.eventpulse.security.UserPrincipal;
import com.eventpulse.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "User registration, login, and profile management")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new participant or organizer account")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and issue JWT token")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/oauth/supabase")
    @Operation(summary = "Authenticate via verified Supabase OAuth session and issue EventPulse JWT token")
    public ResponseEntity<AuthResponse> authenticateWithSupabase(@Valid @RequestBody SupabaseOAuthRequest request) {
        return ResponseEntity.ok(authService.authenticateWithSupabase(request));
    }

    @GetMapping("/me")
    @Operation(summary = "Get currently authenticated user profile")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(authService.getCurrentUser(principal.getId()));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update authenticated user profile")
    public ResponseEntity<UserResponse> updateProfile(@AuthenticationPrincipal UserPrincipal principal,
                                                      @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(authService.updateProfile(principal.getId(), request));
    }
}
