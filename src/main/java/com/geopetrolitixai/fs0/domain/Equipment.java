package com.geopetrolitixai.fs0.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

@Entity
@Table(name = "equipment")
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "facility_id", nullable = false)
    private Facility facility;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_type_id", nullable = false)
    private EquipmentType equipmentType;

    @Column(nullable = false)
    private String name;

    @Column(name = "position_rel_x")
    private BigDecimal positionRelX;

    @Column(name = "position_rel_y")
    private BigDecimal positionRelY;

    @Column(name = "position_rel_z")
    private BigDecimal positionRelZ;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata_json", nullable = false, columnDefinition = "jsonb")
    private String metadataJson = "{}";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Facility getFacility() { return facility; }
    public void setFacility(Facility facility) { this.facility = facility; }

    public EquipmentType getEquipmentType() { return equipmentType; }
    public void setEquipmentType(EquipmentType equipmentType) { this.equipmentType = equipmentType; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getPositionRelX() { return positionRelX; }
    public void setPositionRelX(BigDecimal positionRelX) { this.positionRelX = positionRelX; }

    public BigDecimal getPositionRelY() { return positionRelY; }
    public void setPositionRelY(BigDecimal positionRelY) { this.positionRelY = positionRelY; }

    public BigDecimal getPositionRelZ() { return positionRelZ; }
    public void setPositionRelZ(BigDecimal positionRelZ) { this.positionRelZ = positionRelZ; }

    public String getMetadataJson() { return metadataJson; }
    public void setMetadataJson(String metadataJson) { this.metadataJson = metadataJson; }
}