package com.eventpulse.dto.response;

public record EventAnalyticsResponse(
    Long eventId,
    String eventName,
    long maxParticipants,
    long confirmedSeats,
    long availableSeats,
    long waitlistedEntries,
    long waitlistedSeats,
    long cancelledRegistrations,
    long individualRegistrations,
    long teamRegistrations,
    long checkedInCount,
    double attendanceRatePercent,
    long refundsNotRequired,
    long refundsPending,
    long refundsProcessed,
    long pendingRefundAmountPaise
) {}
