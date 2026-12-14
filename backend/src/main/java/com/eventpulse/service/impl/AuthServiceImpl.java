package com.eventpulse.service.impl;

import com.eventpulse.dto.request.LoginRequest;
import com.eventpulse.dto.request.RegisterRequest;
import com.eventpulse.dto.request.SupabaseOAuthRequest;
import com.eventpulse.dto.request.UpdateProfileRequest;
import com.eventpulse.dto.response.AuthResponse;
import com.eventpulse.dto.response.UserResponse;
import com.eventpulse.entity.User;
import com.eventpulse.enums.UserRole;
import com.eventpulse.exception.BadRequestException;
import com.eventpulse.exception.ConflictException;
import com.eventpulse.exception.ResourceNotFoundException;
import com.eventpulse.exception.UnauthorizedException;
import com.eventpulse.repository.UserRepository;
import com.eventpulse.security.JwtService;
import com.eventpulse.security.SupabaseTokenClaims;
import com.eventpulse.security.SupabaseTokenVerifier;
import com.eventpulse.security.UserPrincipal;
import com.eventpulse.service.AuthService;
import com.eventpulse.util.EntityMapper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final SupabaseTokenVerifier supabaseTokenVerifier;

    public AuthServiceImpl(UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           AuthenticationManager authenticationManager,
                           JwtService jwtService,
                           SupabaseTokenVerifier supabaseTokenVerifier) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.supabaseTokenVerifier = supabaseTokenVerifier;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        UserRole assignedRole = request.role() != null ? request.role() : UserRole.PARTICIPANT;
        String organization = trimOrNull(request.organization());
        if (assignedRole == UserRole.ORGANIZER && organization == null) {
            throw new BadRequestException("Organization name is required when registering as an organizer.");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(assignedRole);
        user.setOrganization(organization);
        user.setPhone(trimOrNull(request.phone()));
        user.setBio(trimOrNull(request.bio()));

        User saved = userRepository.save(user);
        UserPrincipal principal = new UserPrincipal(saved);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, jwtService.getExpirationMs(), EntityMapper.toUserResponse(saved));
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password())
        );
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        User user = userRepository.findById(principal.getId())
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, jwtService.getExpirationMs(), EntityMapper.toUserResponse(user));
    }

    @Override
    @Transactional
    public AuthResponse authenticateWithSupabase(SupabaseOAuthRequest request) {
        SupabaseTokenClaims claims = supabaseTokenVerifier.verify(request.accessToken());
        if (!claims.emailVerified()) {
            throw new UnauthorizedException("A verified email address is required for Google sign-in.");
        }

        String normalizedEmail = claims.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);

        if (user == null) {
            UserRole assignedRole = request.role() != null ? request.role() : UserRole.PARTICIPANT;
            String organization = trimOrNull(request.organization());
            if (assignedRole == UserRole.ORGANIZER && organization == null) {
                throw new BadRequestException("Organization name is required when registering as an organizer.");
            }

            User newUser = new User();
            newUser.setFullName(normalizeDisplayName(claims.fullName()));
            newUser.setEmail(normalizedEmail);
            newUser.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString() + UUID.randomUUID()));
            newUser.setRole(assignedRole);
            newUser.setOrganization(organization);
            user = userRepository.save(newUser);
        }

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, jwtService.getExpirationMs(), EntityMapper.toUserResponse(user));
    }

    private String normalizeDisplayName(String rawName) {
        if (rawName == null) {
            return "EventPulse User";
        }
        String trimmed = rawName.trim();
        if (trimmed.length() < 2) {
            return "EventPulse User";
        }
        return trimmed.length() > 120 ? trimmed.substring(0, 120) : trimmed;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return EntityMapper.toUserResponse(user);
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        user.setFullName(request.fullName().trim());
        user.setOrganization(trimOrNull(request.organization()));
        user.setPhone(trimOrNull(request.phone()));
        user.setBio(trimOrNull(request.bio()));
        User saved = userRepository.save(user);
        return EntityMapper.toUserResponse(saved);
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
