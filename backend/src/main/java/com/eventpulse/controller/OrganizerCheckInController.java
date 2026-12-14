package com.eventpulse.controller;

import com.eventpulse.dto.request.CheckInVerifyRequest;
import com.eventpulse.dto.response.CheckInResponse;
import com.eventpulse.security.UserPrincipal;
import com.eventpulse.service.CheckInService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/organizer/check-in")
@PreAuthorize("hasRole('ORGANIZER')")
@Tag(name = "Organizer Check-in", description = "QR ticket verification and attendance check-in")
public class OrganizerCheckInController {

    private final CheckInService checkInService;

    public OrganizerCheckInController(CheckInService checkInService) {
        this.checkInService = checkInService;
    }

    @PostMapping("/verify")
    @Operation(summary = "Verify a ticket code without checking in")
    public ResponseEntity<CheckInResponse> verify(@AuthenticationPrincipal UserPrincipal principal,
                                                  @Valid @RequestBody CheckInVerifyRequest request) {
        return ResponseEntity.ok(checkInService.verifyTicket(principal.getId(), request.ticketCode(), request.eventId()));
    }

    @PostMapping("/{ticketCode}")
    @Operation(summary = "Check in an attendee using their opaque ticket code")
    public ResponseEntity<CheckInResponse> checkIn(@AuthenticationPrincipal UserPrincipal principal,
                                                   @PathVariable String ticketCode,
                                                   @RequestParam(required = false) Long eventId) {
        return ResponseEntity.ok(checkInService.checkInTicket(principal.getId(), ticketCode, eventId));
    }
}
