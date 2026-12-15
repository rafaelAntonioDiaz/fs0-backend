package com.geopetrolitixai.fs0.tdengine;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

@Component
public class TdengineCircuitBreaker {

    private static final Logger log = LoggerFactory.getLogger(TdengineCircuitBreaker.class);

    private static final int FAILURE_THRESHOLD = 3;
    private static final Duration OPEN_DURATION = Duration.ofSeconds(30);

    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private volatile Instant openUntil = Instant.MIN;

    public <T> T call(Supplier<T> action) {
        Instant now = Instant.now();
        if (now.isBefore(openUntil)) {
            throw new CircuitOpenException(openUntil);
        }

        try {
            T result = action.get();
            if (consecutiveFailures.get() > 0) {
                log.info("TDengine circuit closed (recovered)");
                consecutiveFailures.set(0);
            }
            return result;
        } catch (RuntimeException e) {
            int failures = consecutiveFailures.incrementAndGet();
            if (failures >= FAILURE_THRESHOLD) {
                openUntil = Instant.now().plus(OPEN_DURATION);
                log.warn("TDengine circuit OPENED after {} failures until {}", failures, openUntil);
            }
            throw e;
        }
    }

    @RestController
    @RequestMapping("/api/dev")
    @Profile("dev")
    public class DevController {
        private final TdengineCircuitBreaker breaker;

        public DevController(TdengineCircuitBreaker breaker) {
            this.breaker = breaker;
        }

        @PostMapping("/circuit-breaker/reset")
        public void reset() {
            breaker.reset();
        }
    }

    public boolean isOpen() {
        return Instant.now().isBefore(openUntil);
    }

    public static class CircuitOpenException extends RuntimeException {
        public final Instant openUntil;

        public CircuitOpenException(Instant openUntil) {
            super("TDengine circuit open until " + openUntil);
            this.openUntil = openUntil;
        }
    }


    public void reset() {
        consecutiveFailures.set(0);
        openUntil = Instant.MIN;
    }
}