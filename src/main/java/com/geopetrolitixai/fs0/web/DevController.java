package com.geopetrolitixai.fs0.web;

import com.geopetrolitixai.fs0.domain.Asset;
import com.geopetrolitixai.fs0.domain.Well;
import com.geopetrolitixai.fs0.repository.AssetRepository;
import com.geopetrolitixai.fs0.repository.WellRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/dev")
public class DevController {

    private final AssetRepository assets;
    private final WellRepository wells;

    public DevController(AssetRepository assets, WellRepository wells) {
        this.assets = assets;
        this.wells = wells;
    }

    /**
     * Crea N pozos sintéticos en el activo indicado (para load test CA-FS-G13).
     * Idempotente: borra los pozos previos cuyo uwiApi empieza por "LOAD-".
     */
    @PostMapping("/seed-wells")
    public SeedResponse seedWells(@RequestParam(name = "asset_id") UUID assetId,
                                  @RequestParam(name = "count", defaultValue = "500") int count) {
        Asset asset = assets.findById(assetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset not found"));

        // Borrar previos "LOAD-*"
        wells.findByAssetId(assetId).stream()
                .filter(w -> w.getUwiApi() != null && w.getUwiApi().startsWith("LOAD-"))
                .forEach(wells::delete);

        // Crear N pozos
        for (int i = 1; i <= count; i++) {
            Well w = new Well();
            w.setAsset(asset);
            w.setUwiApi("LOAD-" + i);
            w.setName("LOAD-POZO-" + i);
            w.setStatus("active");
            w.setLiftType(i % 2 == 0 ? "ESP" : "bombeo_mecanico");
            w.setDepth(new BigDecimal(2000 + (i % 500) * 10));
            w.setKbElevation(new BigDecimal("25.0"));
            w.setWaterDepth(new BigDecimal("120.5"));
            w.setPositionRelX(new BigDecimal(i * 10));
            w.setPositionRelY(new BigDecimal(i * 5));
            w.setPositionRelZ(BigDecimal.ZERO);
            w.setAzimuthReference("grid");
            wells.save(w);
        }

        long total = wells.findByAssetId(assetId).size();
        return new SeedResponse(count, total);
    }

    public record SeedResponse(int created, long totalWellsForAsset) {}
}