package com.eventpulse.dto.response;

import com.eventpulse.enums.EventCategory;
import com.eventpulse.enums.EventMode;
import com.eventpulse.enums.EventRegistrationType;
import com.eventpulse.enums.EventStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record EventResponse(
    Long id,
    String name,
    String slug,
    String description,
    EventCategory category,
    String bannerUrl,
    Instant startDateTime,
    Instant endDateTime,
    String venue,
    EventMode eventMode,
    Integer maxParticipants,
    long confirmedSeats,
    long availableSeats,
    long waitlistedCount,
    Instant registrationDeadline,
    boolean allowIndividual,
    boolean allowTeam,
    Integer minTeamSize,
    Integer maxTeamSize,
    EventStatus status,
    boolean featured,
    EventRegistrationType registrationType,
    BigDecimal registrationFee,
    String currency,
    String cancellationReason,
    Instant cancelledAt,
    Long organizerId,
    String organizerName,
    String organizerOrganization,
    List<SpeakerResponse> speakers,
    List<SponsorResponse> sponsors,
    List<TrackResponse> tracks,
    List<FaqResponse> faqs,
    Instant createdAt,
    Instant updatedAt
) {
    public record SpeakerResponse(String name, String role, String company, String bio) {}
    public record SponsorResponse(String name, String tier, String websiteUrl) {}
    public record TrackResponse(String title, String description) {}
    public record FaqResponse(String question, String answer) {}
}
