package com.eventpulse.service;

import com.eventpulse.dto.request.LoginRequest;
import com.eventpulse.dto.request.RegisterRequest;
import com.eventpulse.dto.request.SupabaseOAuthRequest;
import com.eventpulse.dto.request.UpdateProfileRequest;
import com.eventpulse.dto.response.AuthResponse;
import com.eventpulse.dto.response.UserResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse authenticateWithSupabase(SupabaseOAuthRequest request);
    UserResponse getCurrentUser(Long userId);
    UserResponse updateProfile(Long userId, UpdateProfileRequest request);
}
