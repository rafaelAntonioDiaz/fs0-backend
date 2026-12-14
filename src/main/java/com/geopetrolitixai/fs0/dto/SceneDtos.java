package com.geopetrolitixai.fs0.dto;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public final class SceneDtos {
    private SceneDtos() {}

    public record CreateSceneRequest(
            UUID assetId,
            String sceneVersion,
            Map<String, Object> layers,
            Map<String, Object> cameraPose,
            Map<String, Object> colormap,
            Map<String, Object> facilityPosition,
            String productionAnimationMode,
            Integer livePollIntervalS,
            Double animationSpeed
    ) {}

    public record SceneResponse(
            UUID id,
            UUID assetId,
            String sceneVersion,
            Map<String, Object> layers,
            Map<String, Object> cameraPose,
            Map<String, Object> colormap,
            Map<String, Object> facilityPosition,
            String productionAnimationMode,
            Integer livePollIntervalS,
            Double animationSpeed,
            Boolean isPublic,
            OffsetDateTime createdAt
    ) {}

    public record ShareRequest(
            Long ttlSeconds
    ) {}

    public record ShareResponse(
            String token,
            OffsetDateTime expiresAt
    ) {}
}