package com.geopetrolitixai.fs0.dto;

import java.time.OffsetDateTime;

public record TicketResponse(
        String ticket,
        OffsetDateTime expiresAt
) {}