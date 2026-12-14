package com.geopetrolitixai.fs0.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "scene_definition")
public class SceneDefinition {

    @Id
    @Column(columnDefinition = "uuid")
    private UUID id;

    @PrePersist
    void prePersist() { if (id == null) id = UUID.randomUUID(); }

    @Column(name = "asset_id", nullable = false, columnDefinition = "uuid")
    private UUID assetId;

    @Column(name = "scene_version", nullable = false)
    private String sceneVersion = "v1";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "layers_json", nullable = false, columnDefinition = "jsonb")
    private String layersJson = "{}";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "camera_pose_json", nullable = false, columnDefinition = "jsonb")
    private String cameraPoseJson = "{}";

    @Column(name = "time_cursor")
    private OffsetDateTime timeCursor;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "colormap", nullable = false, columnDefinition = "jsonb")
    private String colormap = "{}";

    @Column(name = "physics_scale", nullable = false, precision = 6, scale = 4)
    private BigDecimal physicsScale = BigDecimal.ONE;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "facility_position_json", nullable = false, columnDefinition = "jsonb")
    private String facilityPositionJson = "{\"x\":0,\"y\":0,\"z\":0}";

    @Column(name = "production_animation_mode", nullable = false)
    private String productionAnimationMode = "surface";    // surface | subsurface | both

    @Column(name = "live_poll_interval_s", nullable = false)
    private Integer livePollIntervalS = 5;                  // 1..300

    @Column(name = "animation_speed", nullable = false, precision = 6, scale = 4)
    private BigDecimal animationSpeed = BigDecimal.ONE;

    @Column(name = "is_public", nullable = false)
    private Boolean isPublic = Boolean.FALSE;

    @Column(name = "share_token_hash", length = 128)
    private String shareTokenHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getAssetId() { return assetId; }
    public void setAssetId(UUID assetId) { this.assetId = assetId; }

    public String getSceneVersion() { return sceneVersion; }
    public void setSceneVersion(String sceneVersion) { this.sceneVersion = sceneVersion; }

    public String getLayersJson() { return layersJson; }
    public void setLayersJson(String layersJson) { this.layersJson = layersJson; }

    public String getCameraPoseJson() { return cameraPoseJson; }
    public void setCameraPoseJson(String cameraPoseJson) { this.cameraPoseJson = cameraPoseJson; }

    public OffsetDateTime getTimeCursor() { return timeCursor; }
    public void setTimeCursor(OffsetDateTime timeCursor) { this.timeCursor = timeCursor; }

    public String getColormap() { return colormap; }
    public void setColormap(String colormap) { this.colormap = colormap; }

    public BigDecimal getPhysicsScale() { return physicsScale; }
    public void setPhysicsScale(BigDecimal physicsScale) { this.physicsScale = physicsScale; }

    public String getFacilityPositionJson() { return facilityPositionJson; }
    public void setFacilityPositionJson(String facilityPositionJson) { this.facilityPositionJson = facilityPositionJson; }

    public String getProductionAnimationMode() { return productionAnimationMode; }
    public void setProductionAnimationMode(String productionAnimationMode) { this.productionAnimationMode = productionAnimationMode; }

    public Integer getLivePollIntervalS() { return livePollIntervalS; }
    public void setLivePollIntervalS(Integer livePollIntervalS) { this.livePollIntervalS = livePollIntervalS; }

    public BigDecimal getAnimationSpeed() { return animationSpeed; }
    public void setAnimationSpeed(BigDecimal animationSpeed) { this.animationSpeed = animationSpeed; }

    public Boolean getIsPublic() { return isPublic; }
    public void setIsPublic(Boolean isPublic) { this.isPublic = isPublic; }

    public String getShareTokenHash() { return shareTokenHash; }
    public void setShareTokenHash(String shareTokenHash) { this.shareTokenHash = shareTokenHash; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}