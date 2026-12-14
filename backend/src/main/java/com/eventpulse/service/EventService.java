package com.eventpulse.service;

import com.eventpulse.dto.request.AnnouncementRequest;
import com.eventpulse.dto.request.EventSessionRequest;
import com.eventpulse.dto.request.EventUpsertRequest;
import com.eventpulse.dto.response.*;
import com.eventpulse.enums.EventCategory;
import com.eventpulse.enums.EventMode;
import com.eventpulse.enums.EventStatus;
import java.time.Instant;
import java.util.List;

public interface EventService {
    PageResponse<EventResponse> searchPublicEvents(
        String search,
        EventCategory category,
        EventMode mode,
        Instant fromDate,
        Instant toDate,
        Boolean availableOnly,
        int page,
        int size
    );
    List<EventResponse> getFeaturedEvents();
    EventResponse getPublicEvent(String idOrSlug);
    List<EventSessionResponse> getEventSchedule(Long eventId);
    List<AnnouncementResponse> getPublicAnnouncements(Long eventId);

    // Organizer endpoints
    EventResponse createEvent(Long organizerId, EventUpsertRequest request);
    EventResponse updateEvent(Long organizerId, Long eventId, EventUpsertRequest request);
    void deleteDraftEvent(Long organizerId, Long eventId);
    EventResponse updateEventStatus(Long organizerId, Long eventId, EventStatus newStatus, String cancellationReason);
    EventResponse cancelEvent(Long organizerId, Long eventId, String reason);
    PageResponse<EventResponse> getOrganizerEvents(Long organizerId, int page, int size);
    EventResponse getOrganizerEventById(Long organizerId, Long eventId);

    EventSessionResponse createSession(Long organizerId, Long eventId, EventSessionRequest request);
    void deleteSession(Long organizerId, Long eventId, Long sessionId);

    List<AnnouncementResponse> getOrganizerAnnouncements(Long organizerId, Long eventId);
    AnnouncementResponse createAnnouncement(Long organizerId, Long eventId, AnnouncementRequest request);
    AnnouncementResponse updateAnnouncement(Long organizerId, Long eventId, Long announcementId, AnnouncementRequest request);
    void deleteAnnouncement(Long organizerId, Long eventId, Long announcementId);

    EventAnalyticsResponse getEventAnalytics(Long organizerId, Long eventId);
    OrganizerOverviewResponse getOrganizerOverview(Long organizerId);
}
