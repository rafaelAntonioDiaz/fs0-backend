package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.Pipeline;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PipelineRepository extends JpaRepository<Pipeline, UUID> {
    List<Pipeline> findByAssetId(UUID assetId);
}