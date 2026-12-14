package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.EquipmentComponent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EquipmentComponentRepository extends JpaRepository<EquipmentComponent, Long> {
    List<EquipmentComponent> findByEquipmentId(Long equipmentId);
}