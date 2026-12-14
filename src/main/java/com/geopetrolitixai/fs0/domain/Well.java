package com.geopetrolitixai.fs0.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "well")
public class Well {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @Column(nullable = false)
    private String uwiApi;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String status = "active";

    private String liftType;
    private BigDecimal depth;

    @Column(nullable = false)
    private BigDecimal kbElevation = BigDecimal.ZERO;

    private BigDecimal waterDepth;

    // position_rel (x, y, z) — planos por ahora; @Embeddable en FS-4 con trayectoria
    @Column(name = "position_rel_x")
    private BigDecimal positionRelX;

    @Column(name = "position_rel_y")
    private BigDecimal positionRelY;

    @Column(name = "position_rel_z")
    private BigDecimal positionRelZ;

    @Column(nullable = false)
    private String azimuthReference = "grid";        // grid | true

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    // --- getters / setters ---
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Asset getAsset() { return asset; }
    public void setAsset(Asset asset) { this.asset = asset; }

    public String getUwiApi() { return uwiApi; }
    public void setUwiApi(String uwiApi) { this.uwiApi = uwiApi; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLiftType() { return liftType; }
    public void setLiftType(String liftType) { this.liftType = liftType; }

    public BigDecimal getDepth() { return depth; }
    public void setDepth(BigDecimal depth) { this.depth = depth; }

    public BigDecimal getKbElevation() { return kbElevation; }
    public void setKbElevation(BigDecimal kbElevation) { this.kbElevation = kbElevation; }

    public BigDecimal getWaterDepth() { return waterDepth; }
    public void setWaterDepth(BigDecimal waterDepth) { this.waterDepth = waterDepth; }

    public BigDecimal getPositionRelX() { return positionRelX; }
    public void setPositionRelX(BigDecimal positionRelX) { this.positionRelX = positionRelX; }

    public BigDecimal getPositionRelY() { return positionRelY; }
    public void setPositionRelY(BigDecimal positionRelY) { this.positionRelY = positionRelY; }

    public BigDecimal getPositionRelZ() { return positionRelZ; }
    public void setPositionRelZ(BigDecimal positionRelZ) { this.positionRelZ = positionRelZ; }

    public String getAzimuthReference() { return azimuthReference; }
    public void setAzimuthReference(String azimuthReference) { this.azimuthReference = azimuthReference; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}