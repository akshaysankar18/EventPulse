package com.eventpulse.dto.response;

import java.util.List;

public record OrganizerOverviewResponse(
    long totalEvents,
    long publishedEvents,
    long cancelledEvents,
    long totalRegistrations,
    long confirmedParticipants,
    long waitlistedParticipants,
    long cancelledRegistrations,
    long attendanceCount,
    CancellationRefundSummary cancellationSummary,
    List<EventComparisonItem> eventComparisons,
    List<RegistrationActivityItem> registrationActivity,
    List<EventResponse> upcomingEvents,
    List<RegistrationResponse> recentRegistrations
) {
    public record CancellationRefundSummary(
        long cancelledEventsCount,
        long cancelledRegistrationsCount,
        long refundsNotRequiredCount,
        long refundsPendingCount,
        long refundsProcessedCount,
        long pendingRefundAmountPaise
    ) {}

    public record EventComparisonItem(
        Long eventId,
        String eventName,
        long maxParticipants,
        long confirmedSeats,
        long waitlistedSeats,
        long checkedInCount
    ) {}

    public record RegistrationActivityItem(
        String date,
        long registrations,
        long attendees
    ) {}
}
