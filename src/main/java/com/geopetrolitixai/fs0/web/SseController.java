package com.geopetrolitixai.fs0.web;

import com.geopetrolitixai.fs0.security.SseTicketService;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/visualization")
public class SseController {

    private static final Logger log = LoggerFactory.getLogger(SseController.class);

    private final SseTicketService ticketService;
    private final ScheduledExecutorService heartbeat = Executors.newScheduledThreadPool(2);

    public SseController(SseTicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/stream")
    public SseEmitter stream(@RequestParam("ticket") String ticket) {
        SseTicketService.TicketData data = ticketService.consume(ticket)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid, expired or already used ticket"));

        // 0L = sin timeout; en producción poner, p.ej., 5 min + reconexión con nuevo ticket
        SseEmitter emitter = new SseEmitter(0L);

        emitter.onCompletion(() -> log.info("SSE stream closed (tenant={})", data.tenantId()));
        emitter.onTimeout(() -> log.info("SSE stream timeout (tenant={})", data.tenantId()));
        emitter.onError(e -> log.warn("SSE stream error (tenant={}): {}", data.tenantId(), e.getMessage()));

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data(Map.of(
                            "tenant_id", data.tenantId().toString(),
                            "user_id", data.userId(),
                            "ts", OffsetDateTime.now().toString()
                    )));
        } catch (IOException e) {
            emitter.completeWithError(e);
            return emitter;
        }

        var future = heartbeat.scheduleAtFixedRate(() -> {
            try {
                emitter.send(SseEmitter.event()
                        .name("heartbeat")
                        .data(Map.of(
                                "tenant_id", data.tenantId().toString(),
                                "ts", OffsetDateTime.now().toString(),
                                "source", "fs0-stub"
                        )));
            } catch (IOException e) {
                emitter.complete();
            }
        }, 5, 5, TimeUnit.SECONDS);

        emitter.onCompletion(() -> future.cancel(true));
        emitter.onTimeout(() -> future.cancel(true));
        emitter.onError(e -> future.cancel(true));

        return emitter;
    }

    @PreDestroy
    void shutdown() {
        heartbeat.shutdownNow();
    }
}