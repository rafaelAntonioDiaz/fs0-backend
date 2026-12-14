package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {
}