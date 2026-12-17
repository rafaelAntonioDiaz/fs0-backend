package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.Facility;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface FacilityRepository extends JpaRepository<Facility, UUID> {
    @Query("SELECT f FROM Facility f JOIN FETCH f.facilityType WHERE f.asset.id = :assetId")
    List<Facility> findByAssetIdWithType(@Param("assetId") UUID assetId);

    List<Facility> findByAssetId(UUID assetId);
}