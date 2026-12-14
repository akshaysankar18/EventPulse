package com.eventpulse.controller;

import com.eventpulse.dto.request.*;
import com.eventpulse.dto.response.*;
import com.eventpulse.security.UserPrincipal;
import com.eventpulse.service.EventService;
import com.eventpulse.service.RegistrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/organizer")
@PreAuthorize("hasRole('ORGANIZER')")
@Tag(name = "Organizer Management", description = "Event CRUD, analytics, participants, schedule sessions, and announcements")
public class OrganizerEventController {

    private final EventService eventService;
    private final RegistrationService registrationService;

    public OrganizerEventController(EventService eventService, RegistrationService registrationService) {
        this.eventService = eventService;
        this.registrationService = registrationService;
    }

    @GetMapping("/overview")
    @Operation(summary = "Get organizer dashboard statistics, comparisons, and recent registrations")
    public ResponseEntity<OrganizerOverviewResponse> getOverview(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(eventService.getOrganizerOverview(principal.getId()));
    }

    @GetMapping("/events")
    @Operation(summary = "List events created by the authenticated organizer")
    public ResponseEntity<PageResponse<EventResponse>> getEvents(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(eventService.getOrganizerEvents(principal.getId(), page, size));
    }

    @GetMapping("/events/{id}")
    @Operation(summary = "Get organizer event details by ID (including drafts)")
    public ResponseEntity<EventResponse> getEventById(@AuthenticationPrincipal UserPrincipal principal,
                                                      @PathVariable Long id) {
        return ResponseEntity.ok(eventService.getOrganizerEventById(principal.getId(), id));
    }

    @PostMapping("/events")
    @Operation(summary = "Create a new event in DRAFT status")
    public ResponseEntity<EventResponse> createEvent(@AuthenticationPrincipal UserPrincipal principal,
                                                     @Valid @RequestBody EventUpsertRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.createEvent(principal.getId(), request));
    }

    @PutMapping("/events/{id}")
    @Operation(summary = "Update an existing event owned by the organizer")
    public ResponseEntity<EventResponse> updateEvent(@AuthenticationPrincipal UserPrincipal principal,
                                                     @PathVariable Long id,
                                                     @Valid @RequestBody EventUpsertRequest request) {
        return ResponseEntity.ok(eventService.updateEvent(principal.getId(), id, request));
    }

    @DeleteMapping("/events/{id}")
    @Operation(summary = "Delete an event owned by the organizer (must have no active registrations)")
    public ResponseEntity<Void> deleteDraftEvent(@AuthenticationPrincipal UserPrincipal principal,
                                                 @PathVariable Long id) {
        eventService.deleteDraftEvent(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/events/{id}/status")
    @Operation(summary = "Transition event status (PUBLISH, CLOSE, COMPLETE, CANCEL)")
    public ResponseEntity<EventResponse> updateStatus(@AuthenticationPrincipal UserPrincipal principal,
                                                      @PathVariable Long id,
                                                      @Valid @RequestBody EventStatusUpdateRequest request) {
        return ResponseEntity.ok(
            eventService.updateEventStatus(principal.getId(), id, request.status(), request.cancellationReason())
        );
    }

    @PostMapping("/events/{id}/cancel")
    @Operation(summary = "Cancel an owned event with a mandatory reason, cancel active registrations, and initialize refund tracking")
    public ResponseEntity<EventResponse> cancelEvent(@AuthenticationPrincipal UserPrincipal principal,
                                                     @PathVariable Long id,
                                                     @Valid @RequestBody CancelEventRequest request) {
        return ResponseEntity.ok(eventService.cancelEvent(principal.getId(), id, request.reason()));
    }

    @GetMapping("/events/{id}/analytics")
    @Operation(summary = "Get detailed analytics for an event")
    public ResponseEntity<EventAnalyticsResponse> getAnalytics(@AuthenticationPrincipal UserPrincipal principal,
                                                               @PathVariable Long id) {
        return ResponseEntity.ok(eventService.getEventAnalytics(principal.getId(), id));
    }

    @GetMapping("/events/{id}/registrations")
    @Operation(summary = "List and filter registrations for an event")
    public ResponseEntity<List<RegistrationResponse>> getRegistrations(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long id,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String type,
        @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(
            registrationService.getOrganizerEventRegistrations(principal.getId(), id, status, type, search)
        );
    }

    @GetMapping("/events/{id}/registrations/export")
    @Operation(summary = "Export event participants as CSV")
    public ResponseEntity<byte[]> exportRegistrationsCsv(@AuthenticationPrincipal UserPrincipal principal,
                                                         @PathVariable Long id) {
        String csv = registrationService.exportRegistrationsCsv(principal.getId(), id);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"event-" + id + "-participants.csv\"")
            .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
            .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/events/{id}/waitlist")
    @Operation(summary = "View ordered FIFO waitlist queue for an event")
    public ResponseEntity<List<RegistrationResponse>> getWaitlist(@AuthenticationPrincipal UserPrincipal principal,
                                                                  @PathVariable Long id) {
        return ResponseEntity.ok(registrationService.getOrganizerWaitlist(principal.getId(), id));
    }

    @PostMapping("/events/{id}/sessions")
    @Operation(summary = "Add a schedule session to an event")
    public ResponseEntity<EventSessionResponse> createSession(@AuthenticationPrincipal UserPrincipal principal,
                                                              @PathVariable Long id,
                                                              @Valid @RequestBody EventSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.createSession(principal.getId(), id, request));
    }

    @DeleteMapping("/events/{id}/sessions/{sessionId}")
    @Operation(summary = "Remove a schedule session from an event")
    public ResponseEntity<Void> deleteSession(@AuthenticationPrincipal UserPrincipal principal,
                                              @PathVariable Long id,
                                              @PathVariable Long sessionId) {
        eventService.deleteSession(principal.getId(), id, sessionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/events/{id}/announcements")
    @Operation(summary = "List all announcements (draft & published) for an event")
    public ResponseEntity<List<AnnouncementResponse>> getAnnouncements(@AuthenticationPrincipal UserPrincipal principal,
                                                                       @PathVariable Long id) {
        return ResponseEntity.ok(eventService.getOrganizerAnnouncements(principal.getId(), id));
    }

    @PostMapping("/events/{id}/announcements")
    @Operation(summary = "Create an announcement for an event")
    public ResponseEntity<AnnouncementResponse> createAnnouncement(@AuthenticationPrincipal UserPrincipal principal,
                                                                   @PathVariable Long id,
                                                                   @Valid @RequestBody AnnouncementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.createAnnouncement(principal.getId(), id, request));
    }

    @PutMapping("/events/{id}/announcements/{announcementId}")
    @Operation(summary = "Update or publish an announcement")
    public ResponseEntity<AnnouncementResponse> updateAnnouncement(@AuthenticationPrincipal UserPrincipal principal,
                                                                   @PathVariable Long id,
                                                                   @PathVariable Long announcementId,
                                                                   @Valid @RequestBody AnnouncementRequest request) {
        return ResponseEntity.ok(eventService.updateAnnouncement(principal.getId(), id, announcementId, request));
    }

    @DeleteMapping("/events/{id}/announcements/{announcementId}")
    @Operation(summary = "Delete an announcement")
    public ResponseEntity<Void> deleteAnnouncement(@AuthenticationPrincipal UserPrincipal principal,
                                                   @PathVariable Long id,
                                                   @PathVariable Long announcementId) {
        eventService.deleteAnnouncement(principal.getId(), id, announcementId);
        return ResponseEntity.noContent().build();
    }
}
