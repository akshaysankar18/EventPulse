package com.eventpulse.service;

import com.eventpulse.dto.response.TicketResponse;
import java.util.List;

public interface TicketService {
    List<TicketResponse> getMyTickets(Long userId);
    TicketResponse getTicketByCodeForUser(Long userId, String ticketCode);
    byte[] getTicketQrPng(Long userId, String ticketCode);
}
