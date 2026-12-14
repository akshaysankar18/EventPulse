package com.eventpulse.service.impl;

import com.eventpulse.dto.response.CheckInResponse;
import com.eventpulse.entity.Event;
import com.eventpulse.entity.Registration;
import com.eventpulse.entity.RegistrationAttendee;
import com.eventpulse.entity.User;
import com.eventpulse.enums.EventStatus;
import com.eventpulse.enums.RegistrationStatus;
import com.eventpulse.exception.ConflictException;
import com.eventpulse.exception.ForbiddenException;
import com.eventpulse.exception.ResourceNotFoundException;
import com.eventpulse.repository.EventRepository;
import com.eventpulse.repository.RegistrationAttendeeRepository;
import com.eventpulse.repository.RegistrationRepository;
import com.eventpulse.repository.UserRepository;
import com.eventpulse.service.CheckInService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Service
public class CheckInServiceImpl implements CheckInService {

    private final RegistrationAttendeeRepository attendeeRepository;
    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    public CheckInServiceImpl(RegistrationAttendeeRepository attendeeRepository,
                              RegistrationRepository registrationRepository,
                              EventRepository eventRepository,
                              UserRepository userRepository) {
        this.attendeeRepository = attendeeRepository;
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public CheckInResponse verifyTicket(Long organizerId, String ticketCode, Long eventId) {
        RegistrationAttendee attendee = validateAndLoadAttendee(organizerId, ticketCode, eventId);
        Registration reg = attendee.getRegistration();
        Event event = reg.getEvent();
        boolean already = attendee.getCheckedInAt() != null;

        long confirmed = registrationRepository.countConfirmedSeatsByEventId(event.getId());
        long checkedIn = attendeeRepository.countCheckedInByEventId(event.getId());

        return new CheckInResponse(
            !already,
            already,
            already ? "Ticket was already checked in." : "Ticket is valid and ready for check-in.",
            attendee.getTicketCode(),
            event.getId(),
            event.getName(),
            attendee.getFullName(),
            attendee.getEmail(),
            reg.getRegistrationType(),
            reg.getTeamName(),
            attendee.getCheckedInAt(),
            confirmed,
            checkedIn
        );
    }

    @Override
    @Transactional
    public CheckInResponse checkInTicket(Long organizerId, String ticketCode, Long eventId) {
        RegistrationAttendee initial = validateAndLoadAttendee(organizerId, ticketCode, eventId);
        // Lock event row to serialize concurrent check-in attempts for the same ticket
        Event event = eventRepository.findByIdWithLock(initial.getRegistration().getEvent().getId())
            .orElseThrow(() -> new ResourceNotFoundException("Event not found."));

        RegistrationAttendee attendee = attendeeRepository.findByTicketCode(ticketCode.trim())
            .orElseThrow(() -> new ResourceNotFoundException("Invalid ticket code."));
        Registration reg = attendee.getRegistration();

        if (attendee.getCheckedInAt() != null) {
            throw new ConflictException("Duplicate check-in rejected: this ticket was already checked in at " + attendee.getCheckedInAt() + ".");
        }

        User organizer = userRepository.findById(organizerId)
            .orElseThrow(() -> new ResourceNotFoundException("Organizer not found."));
        attendee.setCheckedInAt(Instant.now());
        attendee.setCheckedInBy(organizer);
        attendeeRepository.save(attendee);

        long confirmed = registrationRepository.countConfirmedSeatsByEventId(event.getId());
        long checkedIn = attendeeRepository.countCheckedInByEventId(event.getId());

        return new CheckInResponse(
            true,
            false,
            "Check-in successful for " + attendee.getFullName() + ".",
            attendee.getTicketCode(),
            event.getId(),
            event.getName(),
            attendee.getFullName(),
            attendee.getEmail(),
            reg.getRegistrationType(),
            reg.getTeamName(),
            attendee.getCheckedInAt(),
            confirmed,
            checkedIn
        );
    }

    private RegistrationAttendee validateAndLoadAttendee(Long organizerId, String ticketCode, Long expectedEventId) {
        if (ticketCode == null || ticketCode.isBlank()) {
            throw new ResourceNotFoundException("Ticket code is required.");
        }
        RegistrationAttendee attendee = attendeeRepository.findByTicketCode(ticketCode.trim())
            .orElseThrow(() -> new ResourceNotFoundException("Invalid ticket code. No matching ticket found."));

        Registration reg = attendee.getRegistration();
        Event event = reg.getEvent();

        if (!event.getOrganizer().getId().equals(organizerId)) {
            throw new ForbiddenException("You are not authorized to check in attendees for this event.");
        }
        if (expectedEventId != null && !event.getId().equals(expectedEventId)) {
            throw new ConflictException("Ticket belongs to \"" + event.getName() + "\", not the selected event.");
        }
        if (reg.getStatus() != RegistrationStatus.REGISTERED) {
            throw new ConflictException("Ticket is not active (registration status: " + reg.getStatus() + ").");
        }
        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.DRAFT) {
            throw new ConflictException("Check-in is not permitted when event status is " + event.getStatus() + ".");
        }
        return attendee;
    }
}
