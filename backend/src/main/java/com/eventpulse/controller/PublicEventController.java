package com.eventpulse.controller;

import com.eventpulse.dto.response.*;
import com.eventpulse.enums.EventCategory;
import com.eventpulse.enums.EventMode;
import com.eventpulse.security.UserPrincipal;
import com.eventpulse.service.EventService;
import com.eventpulse.service.RegistrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/events")
@Tag(name = "Public Events", description = "Public event discovery, details, schedules, announcements, and waitlist status")
public class PublicEventController {

    private final EventService eventService;
    private final RegistrationService registrationService;

    public PublicEventController(EventService eventService, RegistrationService registrationService) {
        this.eventService = eventService;
        this.registrationService = registrationService;
    }

    @GetMapping
    @Operation(summary = "Search and filter published events with pagination")
    public ResponseEntity<PageResponse<EventResponse>> searchEvents(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) EventCategory category,
        @RequestParam(required = false) EventMode mode,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate,
        @RequestParam(required = false) Boolean availableOnly,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "9") int size
    ) {
        return ResponseEntity.ok(
            eventService.searchPublicEvents(search, category, mode, fromDate, toDate, availableOnly, page, size)
        );
    }

    @GetMapping("/featured")
    @Operation(summary = "List featured upcoming published events")
    public ResponseEntity<List<EventResponse>> featured() {
        return ResponseEntity.ok(eventService.getFeaturedEvents());
    }

    @GetMapping("/{idOrSlug}")
    @Operation(summary = "Get public event details by ID or slug")
    public ResponseEntity<EventResponse> getEvent(@PathVariable String idOrSlug) {
        return ResponseEntity.ok(eventService.getPublicEvent(idOrSlug));
    }

    @GetMapping("/{id}/schedule")
    @Operation(summary = "Get sorted schedule sessions for an event")
    public ResponseEntity<List<EventSessionResponse>> getSchedule(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.getEventSchedule(id));
    }

    @GetMapping("/{id}/announcements")
    @Operation(summary = "Get published announcements for an event")
    public ResponseEntity<List<AnnouncementResponse>> getAnnouncements(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.getPublicAnnouncements(id));
    }

    @GetMapping("/{id}/waitlist/status")
    @Operation(summary = "Get capacity and waitlist status for an event")
    public ResponseEntity<WaitlistStatusResponse> getWaitlistStatus(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = principal != null ? principal.getId() : null;
        return ResponseEntity.ok(registrationService.getWaitlistStatus(id, userId));
    }
}
