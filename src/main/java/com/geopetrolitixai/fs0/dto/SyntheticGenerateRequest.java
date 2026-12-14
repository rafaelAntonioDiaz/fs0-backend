package com.geopetrolitixai.fs0.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record SyntheticGenerateRequest(
        UUID assetId,
        OffsetDateTime from,
        OffsetDateTime to,
        Long seed,
        String mode           // "daily" | "accelerated"
) {}