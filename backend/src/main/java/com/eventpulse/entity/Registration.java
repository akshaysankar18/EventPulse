package com.eventpulse.entity;

import com.eventpulse.enums.CancellationSource;
import com.eventpulse.enums.RefundStatus;
import com.eventpulse.enums.RegistrationStatus;
import com.eventpulse.enums.RegistrationType;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "registrations", indexes = {
    @Index(name = "idx_reg_event_status_created", columnList = "event_id, status, created_at"),
    @Index(name = "idx_reg_user_status", columnList = "user_id, status")
})
public class Registration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "registration_type", nullable = false, length = 20)
    private RegistrationType registrationType;

    @Column(name = "team_name", length = 120)
    private String teamName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RegistrationStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "refund_status", nullable = false, length = 30)
    private RefundStatus refundStatus = RefundStatus.NONE;

    @Column(name = "refund_amount_paise", nullable = false)
    private Long refundAmountPaise = 0L;

    @Column(name = "refund_reference", length = 120)
    private String refundReference;

    @Column(name = "refund_reason", length = 500)
    private String refundReason;

    @Column(name = "refund_requested_at")
    private Instant refundRequestedAt;

    @Column(name = "refund_updated_at")
    private Instant refundUpdatedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancellation_source", length = 30)
    private CancellationSource cancellationSource;

    @OneToMany(mappedBy = "registration", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<RegistrationAttendee> attendees = new ArrayList<>();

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

    public void addAttendee(RegistrationAttendee attendee) {
        attendee.setRegistration(this);
        this.attendees.add(attendee);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public RegistrationType getRegistrationType() { return registrationType; }
    public void setRegistrationType(RegistrationType registrationType) { this.registrationType = registrationType; }

    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }

    public RegistrationStatus getStatus() { return status; }
    public void setStatus(RegistrationStatus status) { this.status = status; }

    public RefundStatus getRefundStatus() { return refundStatus; }
    public void setRefundStatus(RefundStatus refundStatus) { this.refundStatus = refundStatus; }

    public Long getRefundAmountPaise() { return refundAmountPaise; }
    public void setRefundAmountPaise(Long refundAmountPaise) { this.refundAmountPaise = refundAmountPaise; }

    public String getRefundReference() { return refundReference; }
    public void setRefundReference(String refundReference) { this.refundReference = refundReference; }

    public String getRefundReason() { return refundReason; }
    public void setRefundReason(String refundReason) { this.refundReason = refundReason; }

    public Instant getRefundRequestedAt() { return refundRequestedAt; }
    public void setRefundRequestedAt(Instant refundRequestedAt) { this.refundRequestedAt = refundRequestedAt; }

    public Instant getRefundUpdatedAt() { return refundUpdatedAt; }
    public void setRefundUpdatedAt(Instant refundUpdatedAt) { this.refundUpdatedAt = refundUpdatedAt; }

    public Instant getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(Instant cancelledAt) { this.cancelledAt = cancelledAt; }

    public CancellationSource getCancellationSource() { return cancellationSource; }
    public void setCancellationSource(CancellationSource cancellationSource) { this.cancellationSource = cancellationSource; }

    public List<RegistrationAttendee> getAttendees() { return attendees; }
    public void setAttendees(List<RegistrationAttendee> attendees) { this.attendees = attendees; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
