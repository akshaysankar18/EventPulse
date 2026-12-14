package com.eventpulse.controller;

import com.eventpulse.dto.request.IndividualRegistrationRequest;
import com.eventpulse.dto.request.TeamRegistrationRequest;
import com.eventpulse.dto.response.RegistrationResponse;
import com.eventpulse.security.UserPrincipal;
import com.eventpulse.service.RegistrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/registrations")
@Tag(name = "Registrations", description = "Individual and team event registrations, waitlist joining, and cancellation")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/individual")
    @Operation(summary = "Register as an individual or join waitlist")
    public ResponseEntity<RegistrationResponse> registerIndividual(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody IndividualRegistrationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(registrationService.registerIndividual(principal.getId(), request));
    }

    @PostMapping("/team")
    @Operation(summary = "Register as a team or join waitlist")
    public ResponseEntity<RegistrationResponse> registerTeam(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody TeamRegistrationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(registrationService.registerTeam(principal.getId(), request));
    }

    @GetMapping("/my")
    @Operation(summary = "List registrations for the authenticated user")
    public ResponseEntity<List<RegistrationResponse>> myRegistrations(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(registrationService.getMyRegistrations(principal.getId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get registration details by ID")
    public ResponseEntity<RegistrationResponse> getById(@AuthenticationPrincipal UserPrincipal principal,
                                                        @PathVariable Long id) {
        return ResponseEntity.ok(registrationService.getRegistrationById(principal.getId(), id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a registration and trigger automatic waitlist promotion")
    public ResponseEntity<RegistrationResponse> cancel(@AuthenticationPrincipal UserPrincipal principal,
                                                       @PathVariable Long id) {
        return ResponseEntity.ok(registrationService.cancelRegistration(principal.getId(), id));
    }
}
