package com.geopetrolitixai.fs0.web;

import com.geopetrolitixai.fs0.tdengine.TdengineCircuitBreaker;
import com.geopetrolitixai.fs0.tdengine.TdengineUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(TdengineUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleTdengine(TdengineUnavailableException e) {
        int retryAfter = 30;
        Throwable cause = e.getCause();
        if (cause instanceof TdengineCircuitBreaker.CircuitOpenException coe) {
            long seconds = Math.max(1, Duration.between(Instant.now(), coe.openUntil).toSeconds());
            retryAfter = (int) seconds;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", "DEPENDENCY_UNAVAILABLE");
        body.put("dependency", "tdengine");
        body.put("retry_after_s", retryAfter);
        body.put("message", e.getMessage());

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header("Retry-After", String.valueOf(retryAfter))
                .body(body);
    }
}