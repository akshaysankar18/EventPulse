package com.eventpulse.controller;

import com.eventpulse.dto.response.NotificationResponse;
import com.eventpulse.dto.response.ParticipantOverviewResponse;
import com.eventpulse.security.UserPrincipal;
import com.eventpulse.service.NotificationService;
import com.eventpulse.service.RegistrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "Participant & Notifications", description = "Participant dashboard overview and in-app notifications")
public class ParticipantController {

    private final RegistrationService registrationService;
    private final NotificationService notificationService;

    public ParticipantController(RegistrationService registrationService, NotificationService notificationService) {
        this.registrationService = registrationService;
        this.notificationService = notificationService;
    }

    @GetMapping("/participant/overview")
    @Operation(summary = "Get participant dashboard summary, upcoming registrations, and announcements")
    public ResponseEntity<ParticipantOverviewResponse> overview(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(registrationService.getParticipantOverview(principal.getId()));
    }

    @GetMapping("/notifications")
    @Operation(summary = "Get recent in-app notifications for the authenticated user")
    public ResponseEntity<List<NotificationResponse>> notifications(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(notificationService.getMyNotifications(principal.getId()));
    }

    @GetMapping("/notifications/unread-count")
    @Operation(summary = "Get unread notification count")
    public ResponseEntity<Map<String, Long>> unreadCount(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.getUnreadCount(principal.getId())));
    }

    @PatchMapping("/notifications/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<NotificationResponse> markRead(@AuthenticationPrincipal UserPrincipal principal,
                                                         @PathVariable Long id) {
        return ResponseEntity.ok(notificationService.markAsRead(principal.getId(), id));
    }

    @PostMapping("/notifications/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<Void> markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        notificationService.markAllAsRead(principal.getId());
        return ResponseEntity.noContent().build();
    }
}
