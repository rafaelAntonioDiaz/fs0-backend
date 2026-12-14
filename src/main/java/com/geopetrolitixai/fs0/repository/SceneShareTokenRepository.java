package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.SceneShareToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SceneShareTokenRepository extends JpaRepository<SceneShareToken, Long> {
    Optional<SceneShareToken> findByTokenHash(String tokenHash);
    Optional<SceneShareToken> findByIdAndSceneId(Long id, UUID sceneId);
}