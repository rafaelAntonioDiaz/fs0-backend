package com.geopetrolitixai.fs0.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "asset")
public class Asset {

    @Id
    @Column(columnDefinition = "uuid")
    private UUID id;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String type;

    private String location;

    private String businessUnit;

    @Column(nullable = false)
    private String timezone = "America/Bogota";

    private String liftType;

    private BigDecimal tubing;
    private BigDecimal depth;
    private BigDecimal reservoirPressure;
    private BigDecimal pi;
    private BigDecimal glr;
    private BigDecimal vsAzimuth;

    // §4.4 coordenadas
    @Column(nullable = false)
    private String coordinateMode = "relative";      // absolute | relative

    private Double originLat;
    private Double originLon;
    private BigDecimal originElevation;

    @Column(nullable = false)
    private String crs = "EPSG:9377";

    @Column(nullable = false)
    private String defaultAzimuthReference = "grid"; // grid | true

    private BigDecimal declination = BigDecimal.ZERO;
    private BigDecimal convergence = BigDecimal.ZERO;

    @Column(nullable = false)
    private String unitSystemDisplay = "field";      // field | metric

    @Column(nullable = false)
    private String verticalDatumDefault = "KB";      // KB | MSL | GL

    private BigDecimal waterDepth;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    // --- getters / setters ---
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getBusinessUnit() { return businessUnit; }
    public void setBusinessUnit(String businessUnit) { this.businessUnit = businessUnit; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public String getLiftType() { return liftType; }
    public void setLiftType(String liftType) { this.liftType = liftType; }

    public BigDecimal getTubing() { return tubing; }
    public void setTubing(BigDecimal tubing) { this.tubing = tubing; }

    public BigDecimal getDepth() { return depth; }
    public void setDepth(BigDecimal depth) { this.depth = depth; }

    public BigDecimal getReservoirPressure() { return reservoirPressure; }
    public void setReservoirPressure(BigDecimal reservoirPressure) { this.reservoirPressure = reservoirPressure; }

    public BigDecimal getPi() { return pi; }
    public void setPi(BigDecimal pi) { this.pi = pi; }

    public BigDecimal getGlr() { return glr; }
    public void setGlr(BigDecimal glr) { this.glr = glr; }

    public BigDecimal getVsAzimuth() { return vsAzimuth; }
    public void setVsAzimuth(BigDecimal vsAzimuth) { this.vsAzimuth = vsAzimuth; }

    public String getCoordinateMode() { return coordinateMode; }
    public void setCoordinateMode(String coordinateMode) { this.coordinateMode = coordinateMode; }

    public Double getOriginLat() { return originLat; }
    public void setOriginLat(Double originLat) { this.originLat = originLat; }

    public Double getOriginLon() { return originLon; }
    public void setOriginLon(Double originLon) { this.originLon = originLon; }

    public BigDecimal getOriginElevation() { return originElevation; }
    public void setOriginElevation(BigDecimal originElevation) { this.originElevation = originElevation; }

    public String getCrs() { return crs; }
    public void setCrs(String crs) { this.crs = crs; }

    public String getDefaultAzimuthReference() { return defaultAzimuthReference; }
    public void setDefaultAzimuthReference(String defaultAzimuthReference) { this.defaultAzimuthReference = defaultAzimuthReference; }

    public BigDecimal getDeclination() { return declination; }
    public void setDeclination(BigDecimal declination) { this.declination = declination; }

    public BigDecimal getConvergence() { return convergence; }
    public void setConvergence(BigDecimal convergence) { this.convergence = convergence; }

    public String getUnitSystemDisplay() { return unitSystemDisplay; }
    public void setUnitSystemDisplay(String unitSystemDisplay) { this.unitSystemDisplay = unitSystemDisplay; }

    public String getVerticalDatumDefault() { return verticalDatumDefault; }
    public void setVerticalDatumDefault(String verticalDatumDefault) { this.verticalDatumDefault = verticalDatumDefault; }

    public BigDecimal getWaterDepth() { return waterDepth; }
    public void setWaterDepth(BigDecimal waterDepth) { this.waterDepth = waterDepth; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}