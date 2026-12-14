package com.eventpulse.service.impl;

import com.eventpulse.dto.response.TicketResponse;
import com.eventpulse.entity.Event;
import com.eventpulse.entity.Registration;
import com.eventpulse.entity.RegistrationAttendee;
import com.eventpulse.enums.RegistrationStatus;
import com.eventpulse.exception.ConflictException;
import com.eventpulse.exception.ForbiddenException;
import com.eventpulse.exception.ResourceNotFoundException;
import com.eventpulse.repository.RegistrationAttendeeRepository;
import com.eventpulse.service.TicketService;
import com.eventpulse.util.QrCodeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class TicketServiceImpl implements TicketService {

    private final RegistrationAttendeeRepository attendeeRepository;
    private final QrCodeService qrCodeService;

    public TicketServiceImpl(RegistrationAttendeeRepository attendeeRepository, QrCodeService qrCodeService) {
        this.attendeeRepository = attendeeRepository;
        this.qrCodeService = qrCodeService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> getMyTickets(Long userId) {
        return attendeeRepository.findTicketsByUserId(userId)
            .stream()
            .filter(a -> a.getTicketCode() != null)
            .map(this::toTicketResponse)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TicketResponse getTicketByCodeForUser(Long userId, String ticketCode) {
        RegistrationAttendee attendee = getOwnedConfirmedAttendee(userId, ticketCode);
        return toTicketResponse(attendee);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getTicketQrPng(Long userId, String ticketCode) {
        RegistrationAttendee attendee = getOwnedConfirmedAttendee(userId, ticketCode);
        return qrCodeService.generateQrPng(attendee.getTicketCode(), 320);
    }

    private RegistrationAttendee getOwnedConfirmedAttendee(Long userId, String ticketCode) {
        RegistrationAttendee attendee = attendeeRepository.findByTicketCode(ticketCode)
            .orElseThrow(() -> new ResourceNotFoundException("Ticket not found."));
        Registration reg = attendee.getRegistration();
        if (!reg.getUser().getId().equals(userId) && !reg.getEvent().getOrganizer().getId().equals(userId)) {
            throw new ForbiddenException("You do not have permission to access this ticket.");
        }
        if (reg.getStatus() != RegistrationStatus.REGISTERED) {
            throw new ConflictException("Ticket is not active.");
        }
        return attendee;
    }

    private TicketResponse toTicketResponse(RegistrationAttendee attendee) {
        Registration reg = attendee.getRegistration();
        Event event = reg.getEvent();
        String qrDataUri = qrCodeService.generateQrDataUri(attendee.getTicketCode(), 240);
        return new TicketResponse(
            attendee.getId(),
            reg.getId(),
            event.getId(),
            event.getName(),
            event.getSlug(),
            event.getStartDateTime(),
            event.getEndDateTime(),
            event.getVenue(),
            event.getEventMode(),
            attendee.getFullName(),
            attendee.getEmail(),
            attendee.getTicketCode(),
            qrDataUri,
            reg.getRegistrationType(),
            reg.getTeamName(),
            attendee.getCheckedInAt() != null,
            attendee.getCheckedInAt()
        );
    }
}
