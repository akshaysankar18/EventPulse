package com.eventpulse.service.impl;

import com.eventpulse.dto.request.AnnouncementRequest;
import com.eventpulse.dto.request.EventSessionRequest;
import com.eventpulse.dto.request.EventUpsertRequest;
import com.eventpulse.dto.response.*;
import com.eventpulse.entity.*;
import com.eventpulse.enums.*;
import com.eventpulse.exception.BadRequestException;
import com.eventpulse.exception.ConflictException;
import com.eventpulse.exception.ForbiddenException;
import com.eventpulse.exception.ResourceNotFoundException;
import com.eventpulse.repository.*;
import com.eventpulse.service.EventService;
import com.eventpulse.service.NotificationService;
import com.eventpulse.util.EntityMapper;
import com.eventpulse.util.SlugUtil;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EventServiceImpl implements EventService {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC);

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationAttendeeRepository attendeeRepository;
    private final EventSessionRepository sessionRepository;
    private final AnnouncementRepository announcementRepository;
    private final NotificationRepository notificationRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationService notificationService;
    private final RefundTrackingHelper refundTrackingHelper;

    public EventServiceImpl(EventRepository eventRepository,
                            UserRepository userRepository,
                            RegistrationRepository registrationRepository,
                            RegistrationAttendeeRepository attendeeRepository,
                            EventSessionRepository sessionRepository,
                            AnnouncementRepository announcementRepository,
                            NotificationRepository notificationRepository,
                            PaymentRepository paymentRepository,
                            NotificationService notificationService,
                            RefundTrackingHelper refundTrackingHelper) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.registrationRepository = registrationRepository;
        this.attendeeRepository = attendeeRepository;
        this.sessionRepository = sessionRepository;
        this.announcementRepository = announcementRepository;
        this.notificationRepository = notificationRepository;
        this.paymentRepository = paymentRepository;
        this.notificationService = notificationService;
        this.refundTrackingHelper = refundTrackingHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EventResponse> searchPublicEvents(String search,
                                                          EventCategory category,
                                                          EventMode mode,
                                                          Instant fromDate,
                                                          Instant toDate,
                                                          Boolean availableOnly,
                                                          int page,
                                                          int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);

        Specification<Event> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(root.get("status").in(EventStatus.PUBLISHED, EventStatus.REGISTRATION_CLOSED));

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("venue")), pattern)
                ));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (mode != null) {
                predicates.add(cb.equal(root.get("eventMode"), mode));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startDateTime"), fromDate));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("startDateTime"), toDate));
            }
            if (Boolean.TRUE.equals(availableOnly)) {
                predicates.add(cb.equal(root.get("status"), EventStatus.PUBLISHED));
                predicates.add(cb.greaterThan(root.get("registrationDeadline"), Instant.now()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        List<Event> matching = eventRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "startDateTime"));
        List<EventResponse> mapped = matching.stream()
            .map(this::toEnrichedEventResponse)
            .filter(er -> !Boolean.TRUE.equals(availableOnly) || er.availableSeats() > 0)
            .toList();

        int fromIndex = Math.min(safePage * safeSize, mapped.size());
        int toIndex = Math.min(fromIndex + safeSize, mapped.size());
        List<EventResponse> slice = mapped.subList(fromIndex, toIndex);
        int totalPages = (int) Math.ceil((double) mapped.size() / safeSize);

        return new PageResponse<>(
            slice,
            safePage,
            safeSize,
            mapped.size(),
            totalPages,
            safePage == 0,
            safePage + 1 >= totalPages
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventResponse> getFeaturedEvents() {
        List<Event> featured = new ArrayList<>(
            eventRepository.findTop6ByStatusAndFeaturedTrueOrderByStartDateTimeAsc(EventStatus.PUBLISHED)
        );
        if (featured.size() < 6) {
            Set<Long> seenIds = featured.stream().map(Event::getId).collect(Collectors.toSet());
            Page<Event> fallback = eventRepository.findAll(
                (root, q, cb) -> cb.equal(root.get("status"), EventStatus.PUBLISHED),
                PageRequest.of(0, 6, Sort.by(Sort.Direction.ASC, "startDateTime"))
            );
            for (Event candidate : fallback.getContent()) {
                if (featured.size() >= 6) break;
                if (seenIds.add(candidate.getId())) {
                    featured.add(candidate);
                }
            }
        }
        return featured.stream().map(this::toEnrichedEventResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EventResponse getPublicEvent(String idOrSlug) {
        Event event = resolveEventByIdOrSlug(idOrSlug);
        if (event.getStatus() == EventStatus.DRAFT) {
            throw new ResourceNotFoundException("Event not found.");
        }
        return toEnrichedEventResponse(event);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventSessionResponse> getEventSchedule(Long eventId) {
        ensureEventExists(eventId);
        return sessionRepository.findByEventIdOrderByStartTimeAsc(eventId)
            .stream()
            .map(EntityMapper::toSessionResponse)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getPublicAnnouncements(Long eventId) {
        ensureEventExists(eventId);
        return announcementRepository.findByEventIdAndPublishedTrueOrderByPublishedAtDesc(eventId)
            .stream()
            .map(EntityMapper::toAnnouncementResponse)
            .toList();
    }

    @Override
    @Transactional
    public EventResponse createEvent(Long organizerId, EventUpsertRequest request) {
        User organizer = userRepository.findById(organizerId)
            .orElseThrow(() -> new ResourceNotFoundException("Organizer account not found."));
        validateEventRequest(request);

        Event event = new Event();
        event.setOrganizer(organizer);
        event.setSlug(SlugUtil.toUniqueSlug(request.name()));
        event.setStatus(EventStatus.DRAFT);
        applyEventFields(event, request);

        Event saved = eventRepository.save(event);
        return toEnrichedEventResponse(saved);
    }

    @Override
    @Transactional
    public EventResponse updateEvent(Long organizerId, Long eventId, EventUpsertRequest request) {
        Event event = getOwnedEvent(organizerId, eventId);
        validateEventRequest(request);

        long confirmedSeats = registrationRepository.countConfirmedSeatsByEventId(eventId);
        if (request.maxParticipants() < confirmedSeats) {
            throw new ConflictException(
                "Maximum capacity (" + request.maxParticipants() + ") cannot be less than currently confirmed seats (" + confirmedSeats + ")."
            );
        }

        applyEventFields(event, request);
        Event saved = eventRepository.save(event);
        return toEnrichedEventResponse(saved);
    }

    @Override
    @Transactional
    public void deleteDraftEvent(Long organizerId, Long eventId) {
        Event event = getOwnedEvent(organizerId, eventId);
        long activeRegistrations = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.REGISTERED)
            + registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.WAITLISTED);
        if (activeRegistrations > 0) {
            throw new ConflictException("Cannot delete an event with active registrations. Cancel the event first so participants are notified.");
        }
        List<Registration> remainingRegs = registrationRepository.findByEventIdOrderByCreatedAtDesc(eventId);
        if (!remainingRegs.isEmpty()) {
            paymentRepository.deleteByEventId(eventId);
            registrationRepository.deleteAll(remainingRegs);
        } else {
            paymentRepository.deleteByEventId(eventId);
        }
        sessionRepository.deleteByEventId(eventId);
        announcementRepository.deleteByEventId(eventId);
        notificationRepository.deleteByEventId(eventId);
        eventRepository.delete(event);
    }

    @Override
    @Transactional
    public EventResponse updateEventStatus(Long organizerId, Long eventId, EventStatus newStatus, String cancellationReason) {
        if (newStatus == EventStatus.CANCELLED) {
            return cancelEvent(organizerId, eventId, cancellationReason);
        }

        Event event = getOwnedEvent(organizerId, eventId);
        EventStatus current = event.getStatus();

        if (current == newStatus) {
            return toEnrichedEventResponse(event);
        }
        if (current == EventStatus.CANCELLED || current == EventStatus.COMPLETED) {
            throw new ConflictException("Cannot change status of an event that is already " + current.name() + ".");
        }
        if (current == EventStatus.DRAFT && newStatus != EventStatus.PUBLISHED) {
            throw new ConflictException("Draft events can only be published or cancelled.");
        }

        event.setStatus(newStatus);
        Event saved = eventRepository.save(event);
        return toEnrichedEventResponse(saved);
    }

    @Override
    @Transactional
    public EventResponse cancelEvent(Long organizerId, Long eventId, String reason) {
        if (reason == null || reason.trim().length() < 5) {
            throw new BadRequestException("A cancellation reason of at least 5 characters is required.");
        }
        String trimmedReason = reason.trim();

        Event event = eventRepository.findByIdWithLock(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
        if (!event.getOrganizer().getId().equals(organizerId)) {
            throw new ForbiddenException("Only the event owner can cancel this event.");
        }
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new ConflictException("This event has already been cancelled.");
        }
        if (event.getStatus() == EventStatus.COMPLETED) {
            throw new ConflictException("Completed events cannot be cancelled.");
        }

        User organizer = userRepository.findById(organizerId)
            .orElseThrow(() -> new ResourceNotFoundException("Organizer account not found."));

        Instant now = Instant.now();
        event.setStatus(EventStatus.CANCELLED);
        event.setCancellationReason(trimmedReason);
        event.setCancelledAt(now);
        event.setCancelledBy(organizer);
        Event savedEvent = eventRepository.save(event);

        List<Registration> registrations = registrationRepository.findByEventIdOrderByCreatedAtDesc(eventId);
        List<Registration> newlyCancelled = new ArrayList<>();
        Set<Long> notifiedUserIds = new HashSet<>();

        for (Registration reg : registrations) {
            if (reg.getStatus() == RegistrationStatus.CANCELLED) {
                continue;
            }
            refundTrackingHelper.applyCancellationAndRefundStatus(
                reg,
                savedEvent,
                CancellationSource.EVENT_CANCELLED,
                "Event cancelled by organizer: " + trimmedReason,
                now
            );
            newlyCancelled.add(reg);
        }

        if (!newlyCancelled.isEmpty()) {
            registrationRepository.saveAll(newlyCancelled);
            for (Registration reg : newlyCancelled) {
                if (notifiedUserIds.add(reg.getUser().getId())) {
                    String refundNote = reg.getRefundStatus() == RefundStatus.PENDING
                        ? "Refund status: PENDING (" + reg.getRefundAmountPaise() + " " + savedEvent.getCurrency() + ")."
                        : "Refund status: NOT_REQUIRED (no payment collected).";
                    notificationService.notifyUser(
                        reg.getUser(),
                        savedEvent,
                        "Event Cancelled: " + savedEvent.getName(),
                        "The organizer cancelled \"" + savedEvent.getName() + "\". Reason: " + trimmedReason + " — " + refundNote,
                        NotificationType.EVENT_CANCELLED
                    );
                }
            }
        }

        return toEnrichedEventResponse(savedEvent);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EventResponse> getOrganizerEvents(Long organizerId, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<Event> result = eventRepository.findByOrganizerIdOrderByStartDateTimeDesc(
            organizerId, PageRequest.of(safePage, safeSize)
        );
        List<EventResponse> content = result.getContent().stream()
            .map(this::toEnrichedEventResponse)
            .toList();
        return new PageResponse<>(
            content,
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages(),
            result.isFirst(),
            result.isLast()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public EventResponse getOrganizerEventById(Long organizerId, Long eventId) {
        Event event = getOwnedEvent(organizerId, eventId);
        return toEnrichedEventResponse(event);
    }

    @Override
    @Transactional
    public EventSessionResponse createSession(Long organizerId, Long eventId, EventSessionRequest request) {
        Event event = getOwnedEvent(organizerId, eventId);
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("Session end time must be after start time.");
        }
        if (request.startTime().isBefore(event.getStartDateTime()) || request.endTime().isAfter(event.getEndDateTime())) {
            throw new BadRequestException("Session times must fall within the event's start and end dates.");
        }

        EventSession session = new EventSession();
        session.setEvent(event);
        session.setTitle(request.title().trim());
        session.setDescription(request.description() != null ? request.description().trim() : null);
        session.setSpeakerName(request.speakerName().trim());
        session.setStartTime(request.startTime());
        session.setEndTime(request.endTime());
        session.setVenue(request.venue().trim());
        session.setTrackCategory(request.trackCategory() != null ? request.trackCategory().trim() : null);

        return EntityMapper.toSessionResponse(sessionRepository.save(session));
    }

    @Override
    @Transactional
    public void deleteSession(Long organizerId, Long eventId, Long sessionId) {
        getOwnedEvent(organizerId, eventId);
        EventSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> new ResourceNotFoundException("Session not found."));
        if (!session.getEvent().getId().equals(eventId)) {
            throw new BadRequestException("Session does not belong to the specified event.");
        }
        sessionRepository.delete(session);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getOrganizerAnnouncements(Long organizerId, Long eventId) {
        getOwnedEvent(organizerId, eventId);
        return announcementRepository.findByEventIdOrderByCreatedAtDesc(eventId)
            .stream()
            .map(EntityMapper::toAnnouncementResponse)
            .toList();
    }

    @Override
    @Transactional
    public AnnouncementResponse createAnnouncement(Long organizerId, Long eventId, AnnouncementRequest request) {
        Event event = getOwnedEvent(organizerId, eventId);
        Announcement announcement = new Announcement();
        announcement.setEvent(event);
        announcement.setTitle(request.title().trim());
        announcement.setMessage(request.message().trim());
        announcement.setPublished(request.published());
        if (request.published()) {
            announcement.setPublishedAt(Instant.now());
        }
        Announcement saved = announcementRepository.save(announcement);
        if (saved.isPublished()) {
            notificationService.notifyActiveEventParticipants(
                event,
                event.getName() + ": " + saved.getTitle(),
                saved.getMessage(),
                NotificationType.ANNOUNCEMENT
            );
        }
        return EntityMapper.toAnnouncementResponse(saved);
    }

    @Override
    @Transactional
    public AnnouncementResponse updateAnnouncement(Long organizerId, Long eventId, Long announcementId, AnnouncementRequest request) {
        Event event = getOwnedEvent(organizerId, eventId);
        Announcement announcement = announcementRepository.findById(announcementId)
            .orElseThrow(() -> new ResourceNotFoundException("Announcement not found."));
        if (!announcement.getEvent().getId().equals(eventId)) {
            throw new BadRequestException("Announcement does not belong to the specified event.");
        }

        boolean newlyPublished = !announcement.isPublished() && request.published();
        announcement.setTitle(request.title().trim());
        announcement.setMessage(request.message().trim());
        announcement.setPublished(request.published());
        if (newlyPublished && announcement.getPublishedAt() == null) {
            announcement.setPublishedAt(Instant.now());
        }
        Announcement saved = announcementRepository.save(announcement);

        if (newlyPublished) {
            notificationService.notifyActiveEventParticipants(
                event,
                event.getName() + ": " + saved.getTitle(),
                saved.getMessage(),
                NotificationType.ANNOUNCEMENT
            );
        }
        return EntityMapper.toAnnouncementResponse(saved);
    }

    @Override
    @Transactional
    public void deleteAnnouncement(Long organizerId, Long eventId, Long announcementId) {
        getOwnedEvent(organizerId, eventId);
        Announcement announcement = announcementRepository.findById(announcementId)
            .orElseThrow(() -> new ResourceNotFoundException("Announcement not found."));
        if (!announcement.getEvent().getId().equals(eventId)) {
            throw new BadRequestException("Announcement does not belong to the specified event.");
        }
        announcementRepository.delete(announcement);
    }

    @Override
    @Transactional(readOnly = true)
    public EventAnalyticsResponse getEventAnalytics(Long organizerId, Long eventId) {
        Event event = getOwnedEvent(organizerId, eventId);
        long confirmedSeats = registrationRepository.countConfirmedSeatsByEventId(eventId);
        long availableSeats = Math.max(0L, event.getMaxParticipants() - confirmedSeats);
        long waitlistedEntries = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.WAITLISTED);
        long waitlistedSeats = registrationRepository.countWaitlistedSeatsByEventId(eventId);
        long cancelled = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.CANCELLED);
        List<Registration> regs = registrationRepository.findByEventIdOrderByCreatedAtDesc(eventId);
        long individual = regs.stream().filter(r -> r.getRegistrationType() == RegistrationType.INDIVIDUAL && r.getStatus() != RegistrationStatus.CANCELLED).count();
        long team = regs.stream().filter(r -> r.getRegistrationType() == RegistrationType.TEAM && r.getStatus() != RegistrationStatus.CANCELLED).count();
        long checkedIn = attendeeRepository.countCheckedInByEventId(eventId);
        double rate = confirmedSeats == 0 ? 0.0 : Math.round((checkedIn * 1000.0) / confirmedSeats) / 10.0;

        long refundsNotRequired = regs.stream().filter(r -> r.getRefundStatus() == RefundStatus.NOT_REQUIRED).count();
        long refundsPending = regs.stream().filter(r -> r.getRefundStatus() == RefundStatus.PENDING).count();
        long refundsProcessed = regs.stream().filter(r -> r.getRefundStatus() == RefundStatus.PROCESSED).count();
        long pendingRefundAmountPaise = regs.stream()
            .filter(r -> r.getRefundStatus() == RefundStatus.PENDING)
            .mapToLong(r -> r.getRefundAmountPaise() != null ? r.getRefundAmountPaise() : 0L)
            .sum();

        return new EventAnalyticsResponse(
            event.getId(),
            event.getName(),
            event.getMaxParticipants(),
            confirmedSeats,
            availableSeats,
            waitlistedEntries,
            waitlistedSeats,
            cancelled,
            individual,
            team,
            checkedIn,
            rate,
            refundsNotRequired,
            refundsPending,
            refundsProcessed,
            pendingRefundAmountPaise
        );
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizerOverviewResponse getOrganizerOverview(Long organizerId) {
        long totalEvents = eventRepository.countByOrganizerId(organizerId);
        long publishedEvents = eventRepository.countByOrganizerIdAndStatus(organizerId, EventStatus.PUBLISHED);
        long cancelledEvents = eventRepository.countByOrganizerIdAndStatus(organizerId, EventStatus.CANCELLED);
        long totalRegistrations = registrationRepository.countByEventOrganizerId(organizerId);
        long confirmedParticipants = attendeeRepository.countConfirmedAttendeesByOrganizerId(organizerId);
        long waitlistedParticipants = attendeeRepository.countWaitlistedAttendeesByOrganizerId(organizerId);
        long cancelledRegistrations = registrationRepository.countByEventOrganizerIdAndStatus(organizerId, RegistrationStatus.CANCELLED);
        long attendanceCount = attendeeRepository.countCheckedInByOrganizerId(organizerId);

        List<Event> events = eventRepository.findByOrganizerIdOrderByStartDateTimeDesc(organizerId);
        List<OrganizerOverviewResponse.EventComparisonItem> comparisons = events.stream()
            .limit(8)
            .map(e -> new OrganizerOverviewResponse.EventComparisonItem(
                e.getId(),
                e.getName(),
                e.getMaxParticipants(),
                registrationRepository.countConfirmedSeatsByEventId(e.getId()),
                registrationRepository.countWaitlistedSeatsByEventId(e.getId()),
                attendeeRepository.countCheckedInByEventId(e.getId())
            ))
            .toList();

        List<Registration> allRecent = registrationRepository.findRecentByOrganizerId(organizerId);
        long refundsNotRequired = allRecent.stream().filter(r -> r.getRefundStatus() == RefundStatus.NOT_REQUIRED).count();
        long refundsPending = allRecent.stream().filter(r -> r.getRefundStatus() == RefundStatus.PENDING).count();
        long refundsProcessed = allRecent.stream().filter(r -> r.getRefundStatus() == RefundStatus.PROCESSED).count();
        long pendingAmountPaise = allRecent.stream()
            .filter(r -> r.getRefundStatus() == RefundStatus.PENDING)
            .mapToLong(r -> r.getRefundAmountPaise() != null ? r.getRefundAmountPaise() : 0L)
            .sum();

        OrganizerOverviewResponse.CancellationRefundSummary cancellationSummary =
            new OrganizerOverviewResponse.CancellationRefundSummary(
                cancelledEvents,
                cancelledRegistrations,
                refundsNotRequired,
                refundsPending,
                refundsProcessed,
                pendingAmountPaise
            );

        Map<String, List<Registration>> byDay = allRecent.stream()
            .collect(Collectors.groupingBy(r -> DAY_FMT.format(r.getCreatedAt()), TreeMap::new, Collectors.toList()));
        List<OrganizerOverviewResponse.RegistrationActivityItem> activity = byDay.entrySet().stream()
            .map(entry -> new OrganizerOverviewResponse.RegistrationActivityItem(
                entry.getKey(),
                entry.getValue().size(),
                entry.getValue().stream().mapToLong(r -> r.getAttendees().size()).sum()
            ))
            .toList();

        Instant now = Instant.now();
        List<EventResponse> upcomingEvents = events.stream()
            .filter(e -> e.getStartDateTime().isAfter(now) && e.getStatus() != EventStatus.CANCELLED)
            .sorted(Comparator.comparing(Event::getStartDateTime))
            .limit(5)
            .map(this::toEnrichedEventResponse)
            .toList();

        List<RegistrationResponse> recentRegs = allRecent.stream()
            .limit(8)
            .map(r -> EntityMapper.toRegistrationResponse(r, null))
            .toList();

        return new OrganizerOverviewResponse(
            totalEvents,
            publishedEvents,
            cancelledEvents,
            totalRegistrations,
            confirmedParticipants,
            waitlistedParticipants,
            cancelledRegistrations,
            attendanceCount,
            cancellationSummary,
            comparisons,
            activity,
            upcomingEvents,
            recentRegs
        );
    }

    private Event resolveEventByIdOrSlug(String idOrSlug) {
        if (idOrSlug != null && idOrSlug.chars().allMatch(Character::isDigit)) {
            return eventRepository.findById(Long.parseLong(idOrSlug))
                .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
        }
        return eventRepository.findBySlug(idOrSlug)
            .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
    }

    private void ensureEventExists(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new ResourceNotFoundException("Event not found.");
        }
    }

    private Event getOwnedEvent(Long organizerId, Long eventId) {
        Event event = eventRepository.findById(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
        if (!event.getOrganizer().getId().equals(organizerId)) {
            throw new ForbiddenException("You are not authorized to manage this event.");
        }
        return event;
    }

    private EventResponse toEnrichedEventResponse(Event event) {
        long confirmed = registrationRepository.countConfirmedSeatsByEventId(event.getId());
        long waitlisted = registrationRepository.countWaitlistedSeatsByEventId(event.getId());
        return EntityMapper.toEventResponse(event, confirmed, waitlisted);
    }

    private void validateEventRequest(EventUpsertRequest request) {
        if (!request.endDateTime().isAfter(request.startDateTime())) {
            throw new BadRequestException("Event end date and time must be after start date and time.");
        }
        if (request.registrationDeadline().isAfter(request.endDateTime())) {
            throw new BadRequestException("Registration deadline cannot be after the event ends.");
        }
        if (!request.allowIndividual() && !request.allowTeam()) {
            throw new BadRequestException("At least one registration type (individual or team) must be enabled.");
        }
        if (request.allowTeam()) {
            int min = request.minTeamSize() != null ? request.minTeamSize() : 2;
            int max = request.maxTeamSize() != null ? request.maxTeamSize() : 4;
            if (min > max) {
                throw new BadRequestException("Minimum team size cannot exceed maximum team size.");
            }
            if (max > request.maxParticipants()) {
                throw new BadRequestException("Maximum team size cannot exceed event maximum capacity.");
            }
        }
        EventRegistrationType regType = request.registrationType() != null
            ? request.registrationType()
            : EventRegistrationType.FREE;
        if (regType == EventRegistrationType.PAID) {
            if (request.registrationFee() == null || request.registrationFee().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Registration fee must be greater than ₹0 for paid events.");
            }
        } else if (request.registrationFee() != null && request.registrationFee().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Registration fee cannot be negative.");
        }
    }

    private void applyEventFields(Event event, EventUpsertRequest request) {
        event.setName(request.name().trim());
        event.setDescription(request.description().trim());
        event.setCategory(request.category());
        event.setBannerUrl(request.bannerUrl() != null && !request.bannerUrl().isBlank() ? request.bannerUrl().trim() : null);
        event.setStartDateTime(request.startDateTime());
        event.setEndDateTime(request.endDateTime());
        event.setVenue(request.venue().trim());
        event.setEventMode(request.eventMode());
        event.setMaxParticipants(request.maxParticipants());
        event.setRegistrationDeadline(request.registrationDeadline());
        event.setAllowIndividual(request.allowIndividual());
        event.setAllowTeam(request.allowTeam());
        event.setMinTeamSize(request.minTeamSize() != null ? request.minTeamSize() : 2);
        event.setMaxTeamSize(request.maxTeamSize() != null ? request.maxTeamSize() : 4);
        event.setFeatured(request.featured());

        EventRegistrationType regType = request.registrationType() != null
            ? request.registrationType()
            : EventRegistrationType.FREE;
        event.setRegistrationType(regType);
        if (regType == EventRegistrationType.FREE) {
            event.setRegistrationFee(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        } else {
            event.setRegistrationFee(request.registrationFee().setScale(2, RoundingMode.HALF_UP));
        }

        event.getSpeakers().clear();
        if (request.speakers() != null) {
            request.speakers().forEach(s -> event.getSpeakers().add(
                new SpeakerInfo(s.name().trim(), trimNull(s.role()), trimNull(s.company()), trimNull(s.bio()))
            ));
        }

        event.getSponsors().clear();
        if (request.sponsors() != null) {
            request.sponsors().forEach(s -> event.getSponsors().add(
                new SponsorInfo(s.name().trim(), trimNull(s.tier()), trimNull(s.websiteUrl()))
            ));
        }

        event.getTracks().clear();
        if (request.tracks() != null) {
            request.tracks().forEach(t -> event.getTracks().add(
                new TrackInfo(t.title().trim(), trimNull(t.description()))
            ));
        }

        event.getFaqs().clear();
        if (request.faqs() != null) {
            request.faqs().forEach(f -> event.getFaqs().add(
                new FaqItem(f.question().trim(), f.answer().trim())
            ));
        }
    }

    private String trimNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
