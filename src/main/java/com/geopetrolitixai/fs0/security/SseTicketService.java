package com.geopetrolitixai.fs0.security;

import com.geopetrolitixai.fs0.domain.SseTicket;
import com.geopetrolitixai.fs0.domain.User;
import com.geopetrolitixai.fs0.dto.TicketResponse;
import com.geopetrolitixai.fs0.repository.SseTicketRepository;
import com.geopetrolitixai.fs0.repository.UserRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class SseTicketService {

    private static final Duration TTL = Duration.ofSeconds(60);
    private static final String KEY_PREFIX = "sse_ticket:";

    private final StringRedisTemplate redis;
    private final SseTicketRepository tickets;
    private final UserRepository users;

    public SseTicketService(StringRedisTemplate redis,
                            SseTicketRepository tickets,
                            UserRepository users) {
        this.redis = redis;
        this.tickets = tickets;
        this.users = users;
    }

    @Transactional
    public TicketResponse create(Long userId, UUID tenantId) {
        String ticket = UUID.randomUUID().toString().replace("-", "");
        String hash = sha256(ticket);
        OffsetDateTime expiresAt = OffsetDateTime.now().plus(TTL);

        // Redis: TTL 60 s (fuente de verdad para el "uso único")
        String redisKey = KEY_PREFIX + hash;
        String redisValue = userId + "|" + tenantId;
        redis.opsForValue().set(redisKey, redisValue, TTL);

        // PostgreSQL: auditoría
        User u = users.findById(userId).orElseThrow();
        SseTicket entity = new SseTicket();
        entity.setUser(u);
        entity.setTenantId(tenantId);
        entity.setTicketHash(hash);
        entity.setExpiresAt(expiresAt);
        tickets.save(entity);

        return new TicketResponse(ticket, expiresAt);
    }

    /**
     * Consume un ticket: lo verifica en Redis y, si existe, lo borra (uso único).
     * Devuelve los datos de sesión asociados o vacío si el ticket es inválido/expirado.
     */
    public Optional<TicketData> consume(String ticket) {
        if (ticket == null || ticket.isBlank()) return Optional.empty();

        String hash = sha256(ticket);
        String redisKey = KEY_PREFIX + hash;
        String value = redis.opsForValue().get(redisKey);
        if (value == null) return Optional.empty();

        // Uso único: borrar antes de validar (evita race entre dos réplicas)
        redis.delete(redisKey);

        String[] parts = value.split("\\|", 2);
        if (parts.length != 2) return Optional.empty();

        Long userId = Long.parseLong(parts[0]);
        UUID tenantId = UUID.fromString(parts[1]);

        // Marcar used_at en DB (auditoría)
        tickets.findByTicketHash(hash).ifPresent(t -> {
            t.setUsedAt(OffsetDateTime.now());
            tickets.save(t);
        });

        return Optional.of(new TicketData(userId, tenantId));
    }

    private static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(s.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public record TicketData(Long userId, UUID tenantId) {}
}