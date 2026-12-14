package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.SceneDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SceneDefinitionRepository extends JpaRepository<SceneDefinition, UUID> {
    List<SceneDefinition> findByAssetId(UUID assetId);
}