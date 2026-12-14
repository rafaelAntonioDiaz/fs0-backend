package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.Asset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AssetRepository extends JpaRepository<Asset, UUID> {
    List<Asset> findByTenantId(UUID tenantId);
}