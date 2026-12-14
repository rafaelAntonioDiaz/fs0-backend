package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByTenantIdAndEmail(UUID tenantId, String email);
}