package com.geopetrolitixai.fs0.tdengine;

import com.geopetrolitixai.fs0.domain.GenerationRun;
import com.geopetrolitixai.fs0.domain.Well;
import com.geopetrolitixai.fs0.dto.SyntheticGenerateRequest;
import com.geopetrolitixai.fs0.dto.SyntheticGenerateResponse;
import com.geopetrolitixai.fs0.repository.GenerationRunRepository;
import com.geopetrolitixai.fs0.repository.WellRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.Locale;
import com.geopetrolitixai.fs0.tdengine.TdengineUnavailableException;
import java.sql.SQLException;

@Service
public class SyntheticGeneratorService {

    private static final Logger log = LoggerFactory.getLogger(SyntheticGeneratorService.class);
    private static final String MODEL_ID = "fs0-synthetic";
    private static final String MODEL_VERSION = "v1";

    private final WellRepository wells;
    private final GenerationRunRepository runs;

    @Value("${fs0.tdengine.url}")
    private String url;

    @Value("${fs0.tdengine.username}")
    private String username;

    @Value("${fs0.tdengine.password}")
    private String password;

    public SyntheticGeneratorService(WellRepository wells, GenerationRunRepository runs) {
        this.wells = wells;
        this.runs = runs;
    }


    public SyntheticGenerateResponse generate(SyntheticGenerateRequest req) {
        log.info("TDengine connection URL: {}", url);
        long start = System.currentTimeMillis();
        if (req.assetId() == null) {
            throw new IllegalArgumentException("assetId is required");
        }
        if (req.from() == null || req.to() == null || !req.from().isBefore(req.to())) {
            throw new IllegalArgumentException("from must be before to");
        }

        long seed = req.seed() != null ? req.seed() : Math.abs(req.assetId().hashCode());
        String mode = req.mode() != null ? req.mode() : "accelerated";

        // Idempotencia: si ya existe un run completed con los mismos parámetros, devolverlo
        var existing = runs.findFirstByModelIdAndModelVersionAndSimulatedFromAndSimulatedToAndSeedAndStatus(
                MODEL_ID, MODEL_VERSION, req.from(), req.to(), seed, "completed");
        if (existing.isPresent()) {
            GenerationRun r = existing.get();
            return new SyntheticGenerateResponse(r.getId(), "completed",
                    0, 0, 0, "Idempotent: existing run reused");
        }

        List<Well> assetWells = wells.findByAssetId(req.assetId());
        if (assetWells.isEmpty()) {
            throw new IllegalArgumentException("No wells found for asset " + req.assetId());
        }

        GenerationRun run = new GenerationRun();
        run.setModelId(MODEL_ID);
        run.setModelVersion(MODEL_VERSION);
        run.setSeed(seed);
        run.setSimulatedFrom(req.from());
        run.setSimulatedTo(req.to());
        run.setStatus("running");
        run = runs.save(run);

        int wellsWritten = 0;
        long seriesWritten = 0;

        try (Connection conn = DriverManager.getConnection(url, username, password)) {

            for (Well w : assetWells) {
                Random rng = new Random(seed + w.getId().hashCode());
                seriesWritten += writeDaily(conn, run.getId(), req, w, rng, mode);
                seriesWritten += writeHighFreq(conn, run.getId(), req, w, rng);
                wellsWritten++;
            }

            writeLog(conn, run.getId(), req.assetId(), wellsWritten, seriesWritten,
                    System.currentTimeMillis() - start);

            run.setStatus("completed");
            runs.save(run);

            long latency = System.currentTimeMillis() - start;
            log.info("Synthetic generation done: run={}, wells={}, series={}, latency={}ms",
                    run.getId(), wellsWritten, seriesWritten, latency);

            return new SyntheticGenerateResponse(run.getId(), "completed",
                    wellsWritten, seriesWritten, latency, "OK");

        } catch (SQLException e) {
            run.setStatus("failed");
            runs.save(run);
            log.error("Synthetic generation failed (TDengine unavailable)", e);
            throw new TdengineUnavailableException("TDengine write failed: " + e.getMessage(), e);
        } catch (Exception e) {
            run.setStatus("failed");
            runs.save(run);
            log.error("Synthetic generation failed", e);
            throw new RuntimeException("Synthetic generation failed: " + e.getMessage(), e);
        }
    }

    private long writeDaily(Connection conn, Long runId, SyntheticGenerateRequest req,
                            Well w, Random rng, String mode) throws Exception {
        String tableName = "wpd_" + shortId(w.getId());
        UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000001");

        long count = 0;
        OffsetDateTime cursor = req.from();
        boolean dayByDay = "daily".equals(mode);

        try (Statement st = conn.createStatement()) {
            while (cursor.isBefore(req.to())) {
                double baseOil = 800 + rng.nextDouble() * 400;
                double oil = baseOil * (1.0 - 0.05 * rng.nextDouble());
                double gas = oil * (0.8 + rng.nextDouble() * 0.4);
                double water = 200 + rng.nextDouble() * 150;
                double bhp = 2500 + rng.nextDouble() * 500;
                double whp = 400 + rng.nextDouble() * 200;
                double choke = 24 + rng.nextInt(8);

                String ts = cursor.toInstant().toString()
                        .replace("T", " ")
                        .replace("Z", "");

                String insertSql = String.format(Locale.US,
                        "INSERT INTO %s USING well_production_daily " +
                                "TAGS ('%s', '%s', '%s', 'oil', 'offshore') " +
                                "VALUES ('%s', %f, %f, %f, %f, %f, %f)",
                        tableName, tenantId, req.assetId(), w.getId(),
                        ts, oil, gas, water, bhp, whp, choke);

                st.addBatch(insertSql);
                count++;

                if (dayByDay) {
                    st.executeBatch();
                }
                cursor = cursor.plusDays(1);
            }
            if (!dayByDay) {
                st.executeBatch();
            }
        }
        return count;
    }

    private long writeHighFreq(Connection conn, Long runId, SyntheticGenerateRequest req,
                               Well w, Random rng) throws Exception {
        String tableName = "hfp_" + shortId(w.getId()) + "_vib";
        UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000001");

        long count = 0;
        OffsetDateTime cursor = req.to().minusDays(7);

        try (Statement st = conn.createStatement()) {
            while (cursor.isBefore(req.to())) {
                double value = 0.5 + rng.nextDouble() * 0.3;
                String ts = cursor.toInstant().toString()
                        .replace("T", " ")
                        .replace("Z", "");

                String insertSql = String.format(Locale.US,
                        "INSERT INTO %s USING high_freq_production " +
                                "TAGS ('%s', '%s', '%s', 'esp.vibration', 'offshore') " +
                                "VALUES ('%s', %f, 100)",
                        tableName, tenantId, req.assetId(), w.getId(),
                        ts, value);

                st.addBatch(insertSql);
                count++;
                cursor = cursor.plusMinutes(5);
            }
            st.executeBatch();
        }
        return count;
    }

    private void writeLog(Connection conn, Long runId, UUID assetId,
                          int wells, long series, long latency) throws Exception {
        String tableName = "sgl_" + shortId(assetId);

        String insertSql = String.format(Locale.US,
                "INSERT INTO %s USING synthetic_generation_log " +
                        "TAGS ('%s', '%s') " +
                        "VALUES (NOW, %d, %d, %d)",
                tableName, runId, assetId, wells, series, latency);

        try (Statement st = conn.createStatement()) {
            st.execute(insertSql);
        }
    }

    private static String shortId(UUID id) {
        return id.toString().replace("-", "").substring(0, 16);
    }
}