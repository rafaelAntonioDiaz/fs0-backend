package com.geopetrolitixai.fs0.service;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.geopetrolitixai.fs0.domain.SceneDefinition;
import com.geopetrolitixai.fs0.domain.SceneShareToken;
import com.geopetrolitixai.fs0.dto.SceneDtos.*;
import com.geopetrolitixai.fs0.repository.SceneDefinitionRepository;
import com.geopetrolitixai.fs0.repository.SceneShareTokenRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class SceneService {

    private static final long DEFAULT_SHARE_TTL_S = 7L * 24 * 3600;   // 7 días
    private static final String KEY_PREFIX = "scene:share:";

    private final SceneDefinitionRepository scenes;
    private final SceneShareTokenRepository shareTokens;
    private final StringRedisTemplate redis;
    private final ObjectMapper json;

    public SceneService(SceneDefinitionRepository scenes,
                        SceneShareTokenRepository shareTokens,
                        StringRedisTemplate redis,
                        ObjectMapper json) {
        this.scenes = scenes;
        this.shareTokens = shareTokens;
        this.redis = redis;
        this.json = json;
    }

    @Transactional
    public SceneResponse create(UUID tenantId, CreateSceneRequest req) {
        if (req.assetId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "assetId is required");
        }
        SceneDefinition s = new SceneDefinition();
        s.setAssetId(req.assetId());
        if (req.sceneVersion() != null) s.setSceneVersion(req.sceneVersion());
        if (req.layers() != null)          s.setLayersJson(toJson(req.layers()));
        if (req.cameraPose() != null)      s.setCameraPoseJson(toJson(req.cameraPose()));
        if (req.colormap() != null)        s.setColormap(toJson(req.colormap()));
        if (req.facilityPosition() != null) s.setFacilityPositionJson(toJson(req.facilityPosition()));
        if (req.productionAnimationMode() != null) {
            if (!req.productionAnimationMode().matches("surface|subsurface|both")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "productionAnimationMode must be surface|subsurface|both");
            }
            s.setProductionAnimationMode(req.productionAnimationMode());
        }
        if (req.livePollIntervalS() != null) {
            if (req.livePollIntervalS() < 1 || req.livePollIntervalS() > 300) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "livePollIntervalS must be in [1, 300]");
            }
            s.setLivePollIntervalS(req.livePollIntervalS());
        }
        if (req.animationSpeed() != null) {
            s.setAnimationSpeed(BigDecimal.valueOf(req.animationSpeed()));
        }
        SceneDefinition saved = scenes.save(s);
        return toResponse(saved);
    }

    public SceneResponse get(UUID sceneId) {
        return scenes.findById(sceneId).map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scene not found"));
    }

    @Transactional
    public ShareResponse share(UUID sceneId, ShareRequest req) {
        SceneDefinition s = scenes.findById(sceneId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scene not found"));

        long ttl = req != null && req.ttlSeconds() != null && req.ttlSeconds() > 0
                ? req.ttlSeconds() : DEFAULT_SHARE_TTL_S;

        String token = UUID.randomUUID().toString().replace("-", "");
        String hash = sha256(token);
        OffsetDateTime expiresAt = OffsetDateTime.now().plusSeconds(ttl);

        // Redis: TTL de la escena compartida (lookup rápido sin JWT)
        redis.opsForValue().set(KEY_PREFIX + hash, sceneId.toString(), Duration.ofSeconds(ttl));

        // DB: auditoría + revocación
        SceneShareToken entity = new SceneShareToken();
        entity.setSceneId(sceneId);
        entity.setTokenHash(hash);
        entity.setExpiresAt(expiresAt);
        shareTokens.save(entity);

        // Marca la escena como pública (opcional, para filtros de UI)
        s.setIsPublic(Boolean.TRUE);
        s.setShareTokenHash(hash);
        scenes.save(s);

        return new ShareResponse(token, expiresAt);
    }

    public Optional<SceneResponse> getShared(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        String hash = sha256(token);
        String sceneIdStr = redis.opsForValue().get(KEY_PREFIX + hash);
        if (sceneIdStr == null) return Optional.empty();
        UUID sceneId = UUID.fromString(sceneIdStr);
        return scenes.findById(sceneId).map(this::toResponse);
    }

    @Transactional
    public void revoke(UUID sceneId, Long tokenId) {
        SceneShareToken t = shareTokens.findByIdAndSceneId(tokenId, sceneId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Share token not found"));
        redis.delete(KEY_PREFIX + t.getTokenHash());
        shareTokens.delete(t);
    }

    private String toJson(Map<String, Object> m) {
        try {
            return json.writeValueAsString(m);
        } catch (Exception e) {
            throw new IllegalStateException("JSON serialization failed", e);
        }
    }

    private Map<String, Object> fromJson(String s) {
        try {
            return json.readValue(s, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private SceneResponse toResponse(SceneDefinition s) {
        return new SceneResponse(
                s.getId(), s.getAssetId(), s.getSceneVersion(),
                fromJson(s.getLayersJson()),
                fromJson(s.getCameraPoseJson()),
                fromJson(s.getColormap()),
                fromJson(s.getFacilityPositionJson()),
                s.getProductionAnimationMode(),
                s.getLivePollIntervalS(),
                s.getAnimationSpeed() == null ? 1.0 : s.getAnimationSpeed().doubleValue(),
                s.getIsPublic(),
                s.getCreatedAt()
        );
    }

    private static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}