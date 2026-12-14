package com.eventpulse.service.impl;

import com.eventpulse.dto.request.IndividualRegistrationRequest;
import com.eventpulse.dto.request.TeamRegistrationRequest;
import com.eventpulse.dto.response.*;
import com.eventpulse.entity.*;
import com.eventpulse.enums.*;
import com.eventpulse.exception.BadRequestException;
import com.eventpulse.exception.ConflictException;
import com.eventpulse.exception.ForbiddenException;
import com.eventpulse.exception.ResourceNotFoundException;
import com.eventpulse.payment.PaymentGateway;
import com.eventpulse.repository.*;
import com.eventpulse.service.NotificationService;
import com.eventpulse.service.RegistrationService;
import com.eventpulse.util.EntityMapper;
import com.eventpulse.util.TicketCodeGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service
public class RegistrationServiceImpl implements RegistrationService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationServiceImpl.class);
    private static final String PROMOTION_POLICY =
        "Strict FIFO queue order: waitlisted entries are promoted automatically in order of creation when " +
        "sufficient seats become available. Team entries are only promoted when remaining capacity fits the entire team; " +
        "smaller entries behind a waiting team do not bypass the head of the queue.";

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;
    private final AnnouncementRepository announcementRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;
    private final RefundTrackingHelper refundTrackingHelper;
    private final PaymentGateway paymentGateway;

    public RegistrationServiceImpl(EventRepository eventRepository,
                                   UserRepository userRepository,
                                   RegistrationRepository registrationRepository,
                                   AnnouncementRepository announcementRepository,
                                   NotificationRepository notificationRepository,
                                   NotificationService notificationService,
                                   RefundTrackingHelper refundTrackingHelper,
                                   PaymentGateway paymentGateway) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.registrationRepository = registrationRepository;
        this.announcementRepository = announcementRepository;
        this.notificationRepository = notificationRepository;
        this.notificationService = notificationService;
        this.refundTrackingHelper = refundTrackingHelper;
        this.paymentGateway = paymentGateway;
    }

    @Override
    @Transactional
    public RegistrationResponse registerIndividual(Long userId, IndividualRegistrationRequest request) {
        Event event = eventRepository.findByIdWithLock(request.eventId())
            .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        validateEventOpenForRegistration(event);
        if (!event.isAllowIndividual()) {
            throw new BadRequestException("Individual registration is not enabled for this event.");
        }
        ensureNoDuplicateRegistration(event.getId(), userId);

        String attendeeName = (request.attendeeName() != null && !request.attendeeName().isBlank())
            ? request.attendeeName().trim() : user.getFullName();
        String attendeeEmail = (request.attendeeEmail() != null && !request.attendeeEmail().isBlank())
            ? request.attendeeEmail().trim().toLowerCase() : user.getEmail().toLowerCase();

        ensureEmailNotAlreadyActive(event.getId(), attendeeEmail);

        long confirmedSeats = registrationRepository.countConfirmedSeatsByEventId(event.getId());
        long availableSeats = event.getMaxParticipants() - confirmedSeats;
        List<Registration> waitlistQueue = registrationRepository.findWaitlistQueueByEventId(event.getId());

        Registration registration = new Registration();
        registration.setEvent(event);
        registration.setUser(user);
        registration.setRegistrationType(RegistrationType.INDIVIDUAL);

        RegistrationAttendee attendee = new RegistrationAttendee();
        attendee.setFullName(attendeeName);
        attendee.setEmail(attendeeEmail);

        if (availableSeats >= 1 && waitlistQueue.isEmpty()) {
            registration.setStatus(RegistrationStatus.REGISTERED);
            attendee.setTicketCode(generateUniqueTicketCode());
            registration.addAttendee(attendee);
            Registration saved = registrationRepository.save(registration);

            notificationService.notifyUser(
                user, event,
                "Registration Confirmed: " + event.getName(),
                "Your individual seat for \"" + event.getName() + "\" is confirmed. Your QR ticket is ready in My Tickets.",
                NotificationType.REGISTRATION_CONFIRMED
            );
            return EntityMapper.toRegistrationResponse(saved, null);
        }

        if (!request.joinWaitlist()) {
            throw new ConflictException("Event is at full capacity or has an active waitlist. Choose 'Join Waitlist' to reserve a spot in the queue.");
        }

        registration.setStatus(RegistrationStatus.WAITLISTED);
        attendee.setTicketCode(null);
        registration.addAttendee(attendee);
        Registration saved = registrationRepository.save(registration);

        int position = computeWaitlistPosition(event.getId(), saved.getId());
        notificationService.notifyUser(
            user, event,
            "Added to Waitlist: " + event.getName(),
            "You are #" + position + " in the waitlist queue for \"" + event.getName() + "\". You will be promoted automatically if a seat opens.",
            NotificationType.WAITLIST_JOINED
        );
        return EntityMapper.toRegistrationResponse(saved, position);
    }

    @Override
    @Transactional
    public RegistrationResponse registerTeam(Long userId, TeamRegistrationRequest request) {
        Event event = eventRepository.findByIdWithLock(request.eventId())
            .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        validateEventOpenForRegistration(event);
        if (!event.isAllowTeam()) {
            throw new BadRequestException("Team registration is not enabled for this event.");
        }
        ensureNoDuplicateRegistration(event.getId(), userId);

        int teamSize = request.members().size();
        if (teamSize < event.getMinTeamSize() || teamSize > event.getMaxTeamSize()) {
            throw new BadRequestException(
                "Team size (" + teamSize + ") must be between " + event.getMinTeamSize() + " and " + event.getMaxTeamSize() + " members."
            );
        }

        Set<String> seenEmails = new HashSet<>();
        for (TeamRegistrationRequest.TeamMemberRequest member : request.members()) {
            String normalized = member.email().trim().toLowerCase();
            if (!seenEmails.add(normalized)) {
                throw new BadRequestException("Duplicate team member email detected: " + normalized);
            }
            ensureEmailNotAlreadyActive(event.getId(), normalized);
        }

        long confirmedSeats = registrationRepository.countConfirmedSeatsByEventId(event.getId());
        long availableSeats = event.getMaxParticipants() - confirmedSeats;
        List<Registration> waitlistQueue = registrationRepository.findWaitlistQueueByEventId(event.getId());

        Registration registration = new Registration();
        registration.setEvent(event);
        registration.setUser(user);
        registration.setRegistrationType(RegistrationType.TEAM);
        registration.setTeamName(request.teamName().trim());

        boolean confirmImmediately = availableSeats >= teamSize && waitlistQueue.isEmpty();
        if (!confirmImmediately && !request.joinWaitlist()) {
            throw new ConflictException(
                "Only " + Math.max(0, availableSeats) + " seat(s) available, but team \"" + request.teamName().trim() +
                "\" requires " + teamSize + " seats. Join the waitlist instead."
            );
        }

        registration.setStatus(confirmImmediately ? RegistrationStatus.REGISTERED : RegistrationStatus.WAITLISTED);
        for (TeamRegistrationRequest.TeamMemberRequest member : request.members()) {
            RegistrationAttendee attendee = new RegistrationAttendee();
            attendee.setFullName(member.fullName().trim());
            attendee.setEmail(member.email().trim().toLowerCase());
            attendee.setTicketCode(confirmImmediately ? generateUniqueTicketCode() : null);
            registration.addAttendee(attendee);
        }

        Registration saved = registrationRepository.save(registration);
        if (confirmImmediately) {
            notificationService.notifyUser(
                user, event,
                "Team Confirmed: " + saved.getTeamName(),
                "Team \"" + saved.getTeamName() + "\" (" + teamSize + " members) is registered for \"" + event.getName() +
                "\". Individual QR tickets have been generated for every team member.",
                NotificationType.REGISTRATION_CONFIRMED
            );
            return EntityMapper.toRegistrationResponse(saved, null);
        }

        int position = computeWaitlistPosition(event.getId(), saved.getId());
        notificationService.notifyUser(
            user, event,
            "Team Waitlisted: " + saved.getTeamName(),
            "Team \"" + saved.getTeamName() + "\" (" + teamSize + " seats) is #" + position +
            " in the waitlist for \"" + event.getName() + "\".",
            NotificationType.WAITLIST_JOINED
        );
        return EntityMapper.toRegistrationResponse(saved, position);
    }

    @Override
    @Transactional
    public RegistrationResponse cancelRegistration(Long userId, Long registrationId) {
        Registration initial = registrationRepository.findById(registrationId)
            .orElseThrow(() -> new ResourceNotFoundException("Registration not found."));
        if (!initial.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You are not authorized to cancel this registration.");
        }

        // Acquire pessimistic lock on the Event row before modifying seats or promoting waitlist
        Event event = eventRepository.findByIdWithLock(initial.getEvent().getId())
            .orElseThrow(() -> new ResourceNotFoundException("Event not found."));

        Registration registration = registrationRepository.findById(registrationId)
            .orElseThrow(() -> new ResourceNotFoundException("Registration not found."));

        if (registration.getStatus() == RegistrationStatus.CANCELLED) {
            throw new ConflictException("This registration has already been cancelled.");
        }
        if (event.getStatus() == EventStatus.COMPLETED) {
            throw new ConflictException("Cannot cancel registration for a completed event.");
        }

        boolean wasRegistered = registration.getStatus() == RegistrationStatus.REGISTERED;
        refundTrackingHelper.applyCancellationAndRefundStatus(
            registration,
            event,
            CancellationSource.PARTICIPANT,
            "Registration cancelled by participant.",
            Instant.now()
        );
        Registration saved = registrationRepository.save(registration);

        notificationService.notifyUser(
            registration.getUser(),
            event,
            "Registration Cancelled: " + event.getName(),
            "Your registration for \"" + event.getName() + "\" has been cancelled.",
            NotificationType.REGISTRATION_CANCELLED
        );

        if (wasRegistered && (event.getStatus() == EventStatus.PUBLISHED || event.getStatus() == EventStatus.REGISTRATION_CLOSED)) {
            promoteWaitlistInStrictFifoOrder(event);
        }

        return EntityMapper.toRegistrationResponse(saved, null);
    }

    private void promoteWaitlistInStrictFifoOrder(Event event) {
        long confirmedSeats = registrationRepository.countConfirmedSeatsByEventId(event.getId());
        long remainingSeats = event.getMaxParticipants() - confirmedSeats;
        if (remainingSeats <= 0) {
            return;
        }

        List<Registration> queue = registrationRepository.findWaitlistQueueByEventId(event.getId());
        for (Registration candidate : queue) {
            int neededSeats = candidate.getAttendees().size();
            if (neededSeats <= remainingSeats) {
                candidate.setStatus(RegistrationStatus.REGISTERED);
                for (RegistrationAttendee attendee : candidate.getAttendees()) {
                    if (attendee.getTicketCode() == null) {
                        attendee.setTicketCode(generateUniqueTicketCode());
                    }
                }
                registrationRepository.save(candidate);
                remainingSeats -= neededSeats;

                String label = candidate.getRegistrationType() == RegistrationType.TEAM
                    ? "Team \"" + candidate.getTeamName() + "\" (" + neededSeats + " seats)"
                    : "Your registration";

                notificationService.notifyUser(
                    candidate.getUser(),
                    event,
                    "Waitlist Promoted: " + event.getName(),
                    label + " has been promoted from the waitlist to confirmed for \"" + event.getName() + "\". QR tickets are now available.",
                    NotificationType.WAITLIST_PROMOTED
                );
                log.info("Promoted registration {} ({} seats) from waitlist for event {}", candidate.getId(), neededSeats, event.getId());
            } else {
                // Strict FIFO policy: do not silently bypass a team that does not yet fit
                log.debug("Waitlist promotion paused at registration {} requiring {} seats (remaining {}) for event {}",
                    candidate.getId(), neededSeats, remainingSeats, event.getId());
                break;
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistrationResponse> getMyRegistrations(Long userId) {
        List<Registration> regs = registrationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return regs.stream()
            .map(r -> EntityMapper.toRegistrationResponse(
                r,
                r.getStatus() == RegistrationStatus.WAITLISTED
                    ? computeWaitlistPosition(r.getEvent().getId(), r.getId())
                    : null
            ))
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RegistrationResponse getRegistrationById(Long userId, Long registrationId) {
        Registration reg = registrationRepository.findById(registrationId)
            .orElseThrow(() -> new ResourceNotFoundException("Registration not found."));
        boolean isOwner = reg.getUser().getId().equals(userId);
        boolean isOrganizer = reg.getEvent().getOrganizer().getId().equals(userId);
        if (!isOwner && !isOrganizer) {
            throw new ForbiddenException("You do not have permission to view this registration.");
        }
        Integer pos = reg.getStatus() == RegistrationStatus.WAITLISTED
            ? computeWaitlistPosition(reg.getEvent().getId(), reg.getId())
            : null;
        return EntityMapper.toRegistrationResponse(reg, pos);
    }

    @Override
    @Transactional(readOnly = true)
    public ParticipantOverviewResponse getParticipantOverview(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        List<Registration> regs = registrationRepository.findByUserIdOrderByCreatedAtDesc(userId);

        long total = regs.size();
        long confirmed = regs.stream().filter(r -> r.getStatus() == RegistrationStatus.REGISTERED).count();
        long waitlisted = regs.stream().filter(r -> r.getStatus() == RegistrationStatus.WAITLISTED).count();
        long activeTickets = regs.stream()
            .filter(r -> r.getStatus() == RegistrationStatus.REGISTERED)
            .mapToLong(r -> r.getAttendees().size())
            .sum();

        Instant now = Instant.now();
        List<RegistrationResponse> upcoming = regs.stream()
            .filter(r -> r.getStatus() != RegistrationStatus.CANCELLED && r.getEvent().getEndDateTime().isAfter(now))
            .sorted(Comparator.comparing(r -> r.getEvent().getStartDateTime()))
            .limit(5)
            .map(r -> EntityMapper.toRegistrationResponse(
                r,
                r.getStatus() == RegistrationStatus.WAITLISTED
                    ? computeWaitlistPosition(r.getEvent().getId(), r.getId())
                    : null
            ))
            .toList();

        List<AnnouncementResponse> announcements = announcementRepository.findRecentPublishedForParticipant(userId)
            .stream()
            .limit(6)
            .map(EntityMapper::toAnnouncementResponse)
            .toList();

        long unreadNotifications = notificationRepository.countByUserIdAndReadFalse(userId);

        return new ParticipantOverviewResponse(
            EntityMapper.toUserResponse(user),
            total,
            confirmed,
            waitlisted,
            activeTickets,
            unreadNotifications,
            upcoming,
            announcements
        );
    }

    @Override
    @Transactional(readOnly = true)
    public WaitlistStatusResponse getWaitlistStatus(Long eventId, Long currentUserIdOrNull) {
        Event event = eventRepository.findById(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event not found."));

        long confirmedSeats = registrationRepository.countConfirmedSeatsByEventId(eventId);
        long availableSeats = Math.max(0L, event.getMaxParticipants() - confirmedSeats);
        List<Registration> queue = registrationRepository.findWaitlistQueueByEventId(eventId);
        long waitlistedSeats = queue.stream().mapToLong(r -> r.getAttendees().size()).sum();

        RegistrationStatus userStatus = null;
        Integer position = null;
        boolean userOnWaitlist = false;

        if (currentUserIdOrNull != null) {
            Optional<Registration> active = registrationRepository.findActiveByEventAndUser(
                eventId, currentUserIdOrNull, List.of(RegistrationStatus.REGISTERED, RegistrationStatus.WAITLISTED)
            );
            if (active.isPresent()) {
                userStatus = active.get().getStatus();
                if (userStatus == RegistrationStatus.WAITLISTED) {
                    userOnWaitlist = true;
                    position = computeWaitlistPosition(eventId, active.get().getId());
                }
            }
        }

        return new WaitlistStatusResponse(
            event.getId(),
            event.getName(),
            event.getMaxParticipants(),
            confirmedSeats,
            availableSeats,
            queue.size(),
            waitlistedSeats,
            userOnWaitlist,
            userStatus,
            position,
            PROMOTION_POLICY
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistrationResponse> getOrganizerEventRegistrations(Long organizerId, Long eventId,
                                                                     String status, String type, String search) {
        verifyOrganizerOwnership(organizerId, eventId);
        List<Registration> all = registrationRepository.findByEventIdOrderByCreatedAtDesc(eventId);
        String q = search != null ? search.trim().toLowerCase() : "";

        return all.stream()
            .filter(r -> status == null || status.isBlank() || r.getStatus().name().equalsIgnoreCase(status))
            .filter(r -> type == null || type.isBlank() || r.getRegistrationType().name().equalsIgnoreCase(type))
            .filter(r -> {
                if (q.isEmpty()) return true;
                if (r.getUser().getFullName().toLowerCase().contains(q)) return true;
                if (r.getUser().getEmail().toLowerCase().contains(q)) return true;
                if (r.getTeamName() != null && r.getTeamName().toLowerCase().contains(q)) return true;
                return r.getAttendees().stream().anyMatch(a ->
                    a.getFullName().toLowerCase().contains(q) || a.getEmail().toLowerCase().contains(q)
                );
            })
            .map(r -> EntityMapper.toRegistrationResponse(
                r,
                r.getStatus() == RegistrationStatus.WAITLISTED
                    ? computeWaitlistPosition(eventId, r.getId())
                    : null
            ))
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistrationResponse> getOrganizerWaitlist(Long organizerId, Long eventId) {
        verifyOrganizerOwnership(organizerId, eventId);
        List<Registration> queue = registrationRepository.findWaitlistQueueByEventId(eventId);
        List<RegistrationResponse> result = new ArrayList<>();
        for (int i = 0; i < queue.size(); i++) {
            result.add(EntityMapper.toRegistrationResponse(queue.get(i), i + 1));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public String exportRegistrationsCsv(Long organizerId, Long eventId) {
        verifyOrganizerOwnership(organizerId, eventId);
        List<Registration> registrations = registrationRepository.findByEventIdOrderByCreatedAtDesc(eventId);
        StringBuilder sb = new StringBuilder();
        sb.append("RegistrationId,Type,Status,TeamName,CaptainName,CaptainEmail,AttendeeName,AttendeeEmail,TicketCode,CheckedInAt,RegisteredAt\n");
        for (Registration reg : registrations) {
            for (RegistrationAttendee att : reg.getAttendees()) {
                sb.append(reg.getId()).append(',')
                  .append(csvEscape(reg.getRegistrationType().name())).append(',')
                  .append(csvEscape(reg.getStatus().name())).append(',')
                  .append(csvEscape(reg.getTeamName())).append(',')
                  .append(csvEscape(reg.getUser().getFullName())).append(',')
                  .append(csvEscape(reg.getUser().getEmail())).append(',')
                  .append(csvEscape(att.getFullName())).append(',')
                  .append(csvEscape(att.getEmail())).append(',')
                  .append(csvEscape(att.getTicketCode())).append(',')
                  .append(csvEscape(att.getCheckedInAt() != null ? att.getCheckedInAt().toString() : "")).append(',')
                  .append(csvEscape(reg.getCreatedAt().toString()))
                  .append('\n');
            }
        }
        return sb.toString();
    }

    private void verifyOrganizerOwnership(Long organizerId, Long eventId) {
        Event event = eventRepository.findById(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
        if (!event.getOrganizer().getId().equals(organizerId)) {
            throw new ForbiddenException("You are not authorized to access participants for this event.");
        }
    }

    private void validateEventOpenForRegistration(Event event) {
        if (event.getStatus() == EventStatus.CANCELLED) {
            String reason = event.getCancellationReason() != null ? " Reason: " + event.getCancellationReason() : "";
            throw new ConflictException("This event has been cancelled and is not accepting registrations." + reason);
        }
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new ConflictException("Registrations are not open for this event (status: " + event.getStatus() + ").");
        }
        if (Instant.now().isAfter(event.getRegistrationDeadline())) {
            throw new ConflictException("The registration deadline for this event has passed.");
        }
        if (event.isPaid() && !paymentGateway.isConfigured()) {
            throw new ConflictException("Online payment integration is not yet available for paid events.");
        }
    }

    private void ensureNoDuplicateRegistration(Long eventId, Long userId) {
        Optional<Registration> existing = registrationRepository.findActiveByEventAndUser(
            eventId, userId, List.of(RegistrationStatus.REGISTERED, RegistrationStatus.WAITLISTED)
        );
        if (existing.isPresent()) {
            throw new ConflictException("You already have an active registration (" + existing.get().getStatus() + ") for this event.");
        }
    }

    private void ensureEmailNotAlreadyActive(Long eventId, String email) {
        List<Registration> matches = registrationRepository.findActiveByEventIdAndAttendeeEmail(
            eventId, email, List.of(RegistrationStatus.REGISTERED, RegistrationStatus.WAITLISTED)
        );
        if (!matches.isEmpty()) {
            throw new ConflictException("Attendee email " + email + " is already part of an active registration for this event.");
        }
    }

    private int computeWaitlistPosition(Long eventId, Long registrationId) {
        List<Registration> queue = registrationRepository.findWaitlistQueueByEventId(eventId);
        for (int i = 0; i < queue.size(); i++) {
            if (queue.get(i).getId().equals(registrationId)) {
                return i + 1;
            }
        }
        return queue.size();
    }

    private String generateUniqueTicketCode() {
        return TicketCodeGenerator.generate();
    }

    private String csvEscape(String value) {
        if (value == null) return "\"\"";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
