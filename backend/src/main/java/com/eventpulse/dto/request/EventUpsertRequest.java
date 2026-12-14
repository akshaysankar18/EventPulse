package com.eventpulse.dto.request;

import com.eventpulse.enums.EventCategory;
import com.eventpulse.enums.EventMode;
import com.eventpulse.enums.EventRegistrationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record EventUpsertRequest(
    @NotBlank(message = "Event name is required")
    @Size(min = 3, max = 160)
    String name,

    @NotBlank(message = "Event description is required")
    @Size(min = 10, max = 10000)
    String description,

    @NotNull(message = "Category is required")
    EventCategory category,

    @Size(max = 600)
    String bannerUrl,

    @NotNull(message = "Start date and time is required")
    Instant startDateTime,

    @NotNull(message = "End date and time is required")
    Instant endDateTime,

    @NotBlank(message = "Venue is required")
    @Size(max = 250)
    String venue,

    @NotNull(message = "Event mode is required")
    EventMode eventMode,

    @NotNull(message = "Maximum participants is required")
    @Min(value = 1, message = "Maximum participants must be at least 1")
    @Max(value = 100000)
    Integer maxParticipants,

    @NotNull(message = "Registration deadline is required")
    Instant registrationDeadline,

    boolean allowIndividual,
    boolean allowTeam,

    @Min(2)
    @Max(20)
    Integer minTeamSize,

    @Min(2)
    @Max(20)
    Integer maxTeamSize,

    boolean featured,

    EventRegistrationType registrationType,

    @DecimalMin(value = "0.00", message = "Registration fee cannot be negative")
    @DecimalMax(value = "1000000.00", message = "Registration fee cannot exceed ₹10,00,000")
    @Digits(integer = 8, fraction = 2, message = "Registration fee must have at most 2 decimal places")
    BigDecimal registrationFee,

    @Valid List<SpeakerDto> speakers,
    @Valid List<SponsorDto> sponsors,
    @Valid List<TrackDto> tracks,
    @Valid List<FaqDto> faqs
) {
    public record SpeakerDto(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 120) String role,
        @Size(max = 120) String company,
        @Size(max = 500) String bio
    ) {}

    public record SponsorDto(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 60) String tier,
        @Size(max = 300) String websiteUrl
    ) {}

    public record TrackDto(
        @NotBlank @Size(max = 120) String title,
        @Size(max = 500) String description
    ) {}

    public record FaqDto(
        @NotBlank @Size(max = 300) String question,
        @NotBlank @Size(max = 1000) String answer
    ) {}
}
