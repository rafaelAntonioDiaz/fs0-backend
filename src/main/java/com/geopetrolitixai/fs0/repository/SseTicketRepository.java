package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.SseTicket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SseTicketRepository extends JpaRepository<SseTicket, Long> {
    Optional<SseTicket> findByTicketHash(String ticketHash);
}