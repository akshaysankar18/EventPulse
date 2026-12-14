package com.eventpulse.dto.response;

import java.util.List;

public record ParticipantOverviewResponse(
    UserResponse user,
    long totalRegistrations,
    long confirmedRegistrations,
    long waitlistedRegistrations,
    long activeTicketsCount,
    long unreadNotificationsCount,
    List<RegistrationResponse> upcomingRegistrations,
    List<AnnouncementResponse> recentAnnouncements
) {}
