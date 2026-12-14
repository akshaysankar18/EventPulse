package com.eventpulse.util;

import com.eventpulse.dto.response.*;
import com.eventpulse.entity.*;
import java.util.List;

public final class EntityMapper {

    private EntityMapper() {}

    public static UserResponse toUserResponse(User user) {
        return new UserResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            user.getOrganization(),
            user.getPhone(),
            user.getBio(),
            user.getCreatedAt()
        );
    }

    public static EventResponse toEventResponse(Event event, long confirmedSeats, long waitlistedSeats) {
        long availableSeats = Math.max(0L, event.getMaxParticipants() - confirmedSeats);
        return new EventResponse(
            event.getId(),
            event.getName(),
            event.getSlug(),
            event.getDescription(),
            event.getCategory(),
            event.getBannerUrl(),
            event.getStartDateTime(),
            event.getEndDateTime(),
            event.getVenue(),
            event.getEventMode(),
            event.getMaxParticipants(),
            confirmedSeats,
            availableSeats,
            waitlistedSeats,
            event.getRegistrationDeadline(),
            event.isAllowIndividual(),
            event.isAllowTeam(),
            event.getMinTeamSize(),
            event.getMaxTeamSize(),
            event.getStatus(),
            event.isFeatured(),
            event.getRegistrationType(),
            event.getRegistrationFee(),
            event.getCurrency(),
            event.getCancellationReason(),
            event.getCancelledAt(),
            event.getOrganizer().getId(),
            event.getOrganizer().getFullName(),
            event.getOrganizer().getOrganization(),
            event.getSpeakers().stream()
                .map(s -> new EventResponse.SpeakerResponse(s.getName(), s.getRole(), s.getCompany(), s.getBio()))
                .toList(),
            event.getSponsors().stream()
                .map(s -> new EventResponse.SponsorResponse(s.getName(), s.getTier(), s.getWebsiteUrl()))
                .toList(),
            event.getTracks().stream()
                .map(t -> new EventResponse.TrackResponse(t.getTitle(), t.getDescription()))
                .toList(),
            event.getFaqs().stream()
                .map(f -> new EventResponse.FaqResponse(f.getQuestion(), f.getAnswer()))
                .toList(),
            event.getCreatedAt(),
            event.getUpdatedAt()
        );
    }

    public static EventSessionResponse toSessionResponse(EventSession session) {
        return new EventSessionResponse(
            session.getId(),
            session.getEvent().getId(),
            session.getTitle(),
            session.getDescription(),
            session.getSpeakerName(),
            session.getStartTime(),
            session.getEndTime(),
            session.getVenue(),
            session.getTrackCategory()
        );
    }

    public static AnnouncementResponse toAnnouncementResponse(Announcement announcement) {
        return new AnnouncementResponse(
            announcement.getId(),
            announcement.getEvent().getId(),
            announcement.getEvent().getName(),
            announcement.getTitle(),
            announcement.getMessage(),
            announcement.isPublished(),
            announcement.getPublishedAt(),
            announcement.getCreatedAt()
        );
    }

    public static NotificationResponse toNotificationResponse(Notification n) {
        return new NotificationResponse(
            n.getId(),
            n.getEvent() != null ? n.getEvent().getId() : null,
            n.getTitle(),
            n.getMessage(),
            n.getType(),
            n.isRead(),
            n.getCreatedAt()
        );
    }

    public static RegistrationResponse toRegistrationResponse(Registration reg, Integer waitlistPosition) {
        List<RegistrationResponse.AttendeeResponse> attendeeDtos = reg.getAttendees().stream()
            .map(a -> new RegistrationResponse.AttendeeResponse(
                a.getId(),
                a.getFullName(),
                a.getEmail(),
                a.getTicketCode(),
                a.getCheckedInAt()
            ))
            .toList();

        Event ev = reg.getEvent();
        return new RegistrationResponse(
            reg.getId(),
            ev.getId(),
            ev.getName(),
            ev.getSlug(),
            ev.getStartDateTime(),
            ev.getEndDateTime(),
            ev.getVenue(),
            ev.getCategory().name(),
            ev.isPaid(),
            ev.getStatus().name(),
            ev.getCancellationReason(),
            reg.getUser().getId(),
            reg.getUser().getFullName(),
            reg.getUser().getEmail(),
            reg.getRegistrationType(),
            reg.getTeamName(),
            reg.getStatus(),
            reg.getCancellationSource(),
            reg.getCancelledAt(),
            reg.getRefundStatus(),
            reg.getRefundAmountPaise(),
            ev.getCurrency(),
            reg.getRefundReference(),
            reg.getRefundReason(),
            reg.getRefundRequestedAt(),
            reg.getRefundUpdatedAt(),
            waitlistPosition,
            attendeeDtos.size(),
            attendeeDtos,
            reg.getCreatedAt(),
            reg.getUpdatedAt()
        );
    }
}
