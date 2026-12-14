package com.geopetrolitixai.fs0.repository;

import com.geopetrolitixai.fs0.domain.GenerationRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface GenerationRunRepository extends JpaRepository<GenerationRun, Long> {
    Optional<GenerationRun> findFirstByModelIdAndModelVersionAndSimulatedFromAndSimulatedToAndSeedAndStatus(
            String modelId, String modelVersion,
            OffsetDateTime simulatedFrom, OffsetDateTime simulatedTo,
            Long seed, String status);
}