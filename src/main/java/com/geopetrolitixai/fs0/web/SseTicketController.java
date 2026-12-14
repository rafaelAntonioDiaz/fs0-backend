package com.geopetrolitixai.fs0.web;

import com.geopetrolitixai.fs0.dto.TicketResponse;
import com.geopetrolitixai.fs0.security.SseTicketService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/visualization")
public class SseTicketController {

    private final SseTicketService ticketService;

    public SseTicketController(SseTicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping("/stream-ticket")
    public TicketResponse createTicket(@AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.parseLong(jwt.getSubject());
        UUID tenantId = UUID.fromString(jwt.getClaimAsString("tid"));
        return ticketService.create(userId, tenantId);
    }
}