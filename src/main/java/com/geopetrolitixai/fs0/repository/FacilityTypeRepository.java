package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.FacilityType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FacilityTypeRepository extends JpaRepository<FacilityType, Long> {
    Optional<FacilityType> findByCode(String code);
}