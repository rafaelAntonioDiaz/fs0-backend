package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.SceneBinding;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SceneBindingRepository extends JpaRepository<SceneBinding, Long> {
    List<SceneBinding> findBySceneId(UUID sceneId);
}