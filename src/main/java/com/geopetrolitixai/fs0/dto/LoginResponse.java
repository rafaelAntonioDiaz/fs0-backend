package com.geopetrolitixai.fs0.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {}