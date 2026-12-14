package com.geopetrolitixai.fs0.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "generation_run")
public class GenerationRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "model_id", nullable = false)
    private String modelId;

    @Column(name = "model_version", nullable = false)
    private String modelVersion;

    @Column(name = "seed")
    private Long seed;

    @Column(name = "simulated_from", nullable = false)
    private OffsetDateTime simulatedFrom;

    @Column(name = "simulated_to", nullable = false)
    private OffsetDateTime simulatedTo;

    @Column(name = "status", nullable = false)
    private String status = "pending";

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getModelId() { return modelId; }
    public void setModelId(String modelId) { this.modelId = modelId; }

    public String getModelVersion() { return modelVersion; }
    public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }

    public Long getSeed() { return seed; }
    public void setSeed(Long seed) { this.seed = seed; }

    public OffsetDateTime getSimulatedFrom() { return simulatedFrom; }
    public void setSimulatedFrom(OffsetDateTime simulatedFrom) { this.simulatedFrom = simulatedFrom; }

    public OffsetDateTime getSimulatedTo() { return simulatedTo; }
    public void setSimulatedTo(OffsetDateTime simulatedTo) { this.simulatedTo = simulatedTo; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}