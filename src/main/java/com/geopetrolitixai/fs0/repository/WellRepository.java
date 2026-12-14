package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.Well;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WellRepository extends JpaRepository<Well, UUID> {
    List<Well> findByAssetId(UUID assetId);
}