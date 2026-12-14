package com.geopetrolitixai.fs0.dto;

public record SyntheticGenerateResponse(
        Long runId,
        String status,
        int wellsWritten,
        long seriesWritten,
        long latencyMs,
        String message
) {}