package com.eventpulse.entity;

import com.eventpulse.enums.EventCategory;
import com.eventpulse.enums.EventMode;
import com.eventpulse.enums.EventRegistrationType;
import com.eventpulse.enums.EventStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "events", indexes = {
    @Index(name = "idx_events_slug", columnList = "slug", unique = true),
    @Index(name = "idx_events_status_start", columnList = "status, start_date_time"),
    @Index(name = "idx_events_organizer", columnList = "organizer_id")
})
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, unique = true, length = 200)
    private String slug;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EventCategory category;

    @Column(name = "banner_url", length = 600)
    private String bannerUrl;

    @Column(name = "start_date_time", nullable = false)
    private Instant startDateTime;

    @Column(name = "end_date_time", nullable = false)
    private Instant endDateTime;

    @Column(nullable = false, length = 250)
    private String venue;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_mode", nullable = false, length = 20)
    private EventMode eventMode;

    @Column(name = "max_participants", nullable = false)
    private Integer maxParticipants;

    @Column(name = "registration_deadline", nullable = false)
    private Instant registrationDeadline;

    @Column(name = "allow_individual", nullable = false)
    private boolean allowIndividual = true;

    @Column(name = "allow_team", nullable = false)
    private boolean allowTeam = false;

    @Column(name = "min_team_size", nullable = false)
    private Integer minTeamSize = 2;

    @Column(name = "max_team_size", nullable = false)
    private Integer maxTeamSize = 4;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EventStatus status = EventStatus.DRAFT;

    @Column(nullable = false)
    private boolean featured = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizer_id", nullable = false)
    private User organizer;

    @Enumerated(EnumType.STRING)
    @Column(name = "registration_type", nullable = false, length = 20)
    private EventRegistrationType registrationType = EventRegistrationType.FREE;

    @Column(name = "registration_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal registrationFee = BigDecimal.ZERO.setScale(2);

    @Column(nullable = false, length = 10)
    private String currency = "INR";

    @Column(name = "cancellation_reason", length = 1000)
    private String cancellationReason;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelled_by_id")
    private User cancelledBy;

    @ElementCollection
    @CollectionTable(name = "event_speakers", joinColumns = @JoinColumn(name = "event_id"))
    @OrderColumn(name = "sort_order")
    private List<SpeakerInfo> speakers = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "event_sponsors", joinColumns = @JoinColumn(name = "event_id"))
    @OrderColumn(name = "sort_order")
    private List<SponsorInfo> sponsors = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "event_tracks", joinColumns = @JoinColumn(name = "event_id"))
    @OrderColumn(name = "sort_order")
    private List<TrackInfo> tracks = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "event_faqs", joinColumns = @JoinColumn(name = "event_id"))
    @OrderColumn(name = "sort_order")
    private List<FaqItem> faqs = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public EventCategory getCategory() { return category; }
    public void setCategory(EventCategory category) { this.category = category; }

    public String getBannerUrl() { return bannerUrl; }
    public void setBannerUrl(String bannerUrl) { this.bannerUrl = bannerUrl; }

    public Instant getStartDateTime() { return startDateTime; }
    public void setStartDateTime(Instant startDateTime) { this.startDateTime = startDateTime; }

    public Instant getEndDateTime() { return endDateTime; }
    public void setEndDateTime(Instant endDateTime) { this.endDateTime = endDateTime; }

    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }

    public EventMode getEventMode() { return eventMode; }
    public void setEventMode(EventMode eventMode) { this.eventMode = eventMode; }

    public Integer getMaxParticipants() { return maxParticipants; }
    public void setMaxParticipants(Integer maxParticipants) { this.maxParticipants = maxParticipants; }

    public Instant getRegistrationDeadline() { return registrationDeadline; }
    public void setRegistrationDeadline(Instant registrationDeadline) { this.registrationDeadline = registrationDeadline; }

    public boolean isAllowIndividual() { return allowIndividual; }
    public void setAllowIndividual(boolean allowIndividual) { this.allowIndividual = allowIndividual; }

    public boolean isAllowTeam() { return allowTeam; }
    public void setAllowTeam(boolean allowTeam) { this.allowTeam = allowTeam; }

    public Integer getMinTeamSize() { return minTeamSize; }
    public void setMinTeamSize(Integer minTeamSize) { this.minTeamSize = minTeamSize; }

    public Integer getMaxTeamSize() { return maxTeamSize; }
    public void setMaxTeamSize(Integer maxTeamSize) { this.maxTeamSize = maxTeamSize; }

    public EventStatus getStatus() { return status; }
    public void setStatus(EventStatus status) { this.status = status; }

    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }

    public User getOrganizer() { return organizer; }
    public void setOrganizer(User organizer) { this.organizer = organizer; }

    public EventRegistrationType getRegistrationType() { return registrationType; }
    public void setRegistrationType(EventRegistrationType registrationType) {
        this.registrationType = registrationType != null ? registrationType : EventRegistrationType.FREE;
    }

    public BigDecimal getRegistrationFee() { return registrationFee; }
    public void setRegistrationFee(BigDecimal registrationFee) {
        this.registrationFee = registrationFee != null ? registrationFee : BigDecimal.ZERO.setScale(2);
    }

    @Transient
    public boolean isPaid() {
        return registrationType == EventRegistrationType.PAID;
    }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }

    public Instant getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(Instant cancelledAt) { this.cancelledAt = cancelledAt; }

    public User getCancelledBy() { return cancelledBy; }
    public void setCancelledBy(User cancelledBy) { this.cancelledBy = cancelledBy; }

    public List<SpeakerInfo> getSpeakers() { return speakers; }
    public void setSpeakers(List<SpeakerInfo> speakers) { this.speakers = speakers != null ? new ArrayList<>(speakers) : new ArrayList<>(); }

    public List<SponsorInfo> getSponsors() { return sponsors; }
    public void setSponsors(List<SponsorInfo> sponsors) { this.sponsors = sponsors != null ? new ArrayList<>(sponsors) : new ArrayList<>(); }

    public List<TrackInfo> getTracks() { return tracks; }
    public void setTracks(List<TrackInfo> tracks) { this.tracks = tracks != null ? new ArrayList<>(tracks) : new ArrayList<>(); }

    public List<FaqItem> getFaqs() { return faqs; }
    public void setFaqs(List<FaqItem> faqs) { this.faqs = faqs != null ? new ArrayList<>(faqs) : new ArrayList<>(); }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
