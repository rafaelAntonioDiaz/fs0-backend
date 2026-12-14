package com.geopetrolitixai.fs0.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "pipeline")
public class Pipeline {

    @Id
    @Column(columnDefinition = "uuid")
    private UUID id;

    @PrePersist
    void prePersist() { if (id == null) id = UUID.randomUUID(); }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @Column(name = "from_node_type", nullable = false, length = 32)
    private String fromNodeType;

    @Column(name = "from_node_id", nullable = false, length = 128)
    private String fromNodeId;

    @Column(name = "to_node_id", nullable = false, length = 128)
    private String toNodeId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "path_json", nullable = false, columnDefinition = "jsonb")
    private String pathJson = "[]";

    @Column(length = 16)
    private String phase;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata_json", nullable = false, columnDefinition = "jsonb")
    private String metadataJson = "{}";

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Asset getAsset() { return asset; }
    public void setAsset(Asset asset) { this.asset = asset; }

    public String getFromNodeType() { return fromNodeType; }
    public void setFromNodeType(String fromNodeType) { this.fromNodeType = fromNodeType; }

    public String getFromNodeId() { return fromNodeId; }
    public void setFromNodeId(String fromNodeId) { this.fromNodeId = fromNodeId; }

    public String getToNodeId() { return toNodeId; }
    public void setToNodeId(String toNodeId) { this.toNodeId = toNodeId; }

    public String getPathJson() { return pathJson; }
    public void setPathJson(String pathJson) { this.pathJson = pathJson; }

    public String getPhase() { return phase; }
    public void setPhase(String phase) { this.phase = phase; }

    public String getMetadataJson() { return metadataJson; }
    public void setMetadataJson(String metadataJson) { this.metadataJson = metadataJson; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}