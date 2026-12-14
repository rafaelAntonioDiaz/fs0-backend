package com.geopetrolitixai.fs0.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "facility")
public class Facility {

    @Id
    @Column(columnDefinition = "uuid")
    private UUID id;

    @PrePersist
    void prePersist() { if (id == null) id = UUID.randomUUID(); }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "facility_type_id", nullable = false)
    private FacilityType facilityType;

    @Column(nullable = false)
    private String name;

    @Column(name = "position_rel_x")
    private BigDecimal positionRelX;

    @Column(name = "position_rel_y")
    private BigDecimal positionRelY;

    @Column(name = "position_rel_z")
    private BigDecimal positionRelZ;

    private String crs;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata_json", nullable = false, columnDefinition = "jsonb")
    private String metadataJson = "{}";

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Asset getAsset() { return asset; }
    public void setAsset(Asset asset) { this.asset = asset; }

    public FacilityType getFacilityType() { return facilityType; }
    public void setFacilityType(FacilityType facilityType) { this.facilityType = facilityType; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getPositionRelX() { return positionRelX; }
    public void setPositionRelX(BigDecimal positionRelX) { this.positionRelX = positionRelX; }

    public BigDecimal getPositionRelY() { return positionRelY; }
    public void setPositionRelY(BigDecimal positionRelY) { this.positionRelY = positionRelY; }

    public BigDecimal getPositionRelZ() { return positionRelZ; }
    public void setPositionRelZ(BigDecimal positionRelZ) { this.positionRelZ = positionRelZ; }

    public String getCrs() { return crs; }
    public void setCrs(String crs) { this.crs = crs; }

    public String getMetadataJson() { return metadataJson; }
    public void setMetadataJson(String metadataJson) { this.metadataJson = metadataJson; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}