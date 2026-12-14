package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.Equipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {
    List<Equipment> findByFacilityId(UUID facilityId);
}