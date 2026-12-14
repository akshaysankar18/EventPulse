package com.eventpulse.controller;

import com.eventpulse.dto.response.TicketResponse;
import com.eventpulse.security.UserPrincipal;
import com.eventpulse.service.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@Tag(name = "Digital Tickets", description = "Access QR tickets and download QR PNG images")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/my")
    @Operation(summary = "List all active QR tickets for the authenticated participant")
    public ResponseEntity<List<TicketResponse>> myTickets(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ticketService.getMyTickets(principal.getId()));
    }

    @GetMapping("/{ticketCode}")
    @Operation(summary = "Get ticket details by opaque ticket code")
    public ResponseEntity<TicketResponse> getTicket(@AuthenticationPrincipal UserPrincipal principal,
                                                    @PathVariable String ticketCode) {
        return ResponseEntity.ok(ticketService.getTicketByCodeForUser(principal.getId(), ticketCode));
    }

    @GetMapping("/{ticketCode}/qr")
    @Operation(summary = "Download QR code PNG image for a ticket")
    public ResponseEntity<byte[]> downloadQr(@AuthenticationPrincipal UserPrincipal principal,
                                             @PathVariable String ticketCode) {
        byte[] png = ticketService.getTicketQrPng(principal.getId(), ticketCode);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + ticketCode + "-qr.png\"")
            .contentType(MediaType.IMAGE_PNG)
            .body(png);
    }
}
