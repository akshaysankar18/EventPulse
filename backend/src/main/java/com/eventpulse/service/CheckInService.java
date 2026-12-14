package com.eventpulse.service;

import com.eventpulse.dto.response.CheckInResponse;

public interface CheckInService {
    CheckInResponse verifyTicket(Long organizerId, String ticketCode, Long eventId);
    CheckInResponse checkInTicket(Long organizerId, String ticketCode, Long eventId);
}
