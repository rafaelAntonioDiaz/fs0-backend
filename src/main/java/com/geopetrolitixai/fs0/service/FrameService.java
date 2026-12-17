package com.geopetrolitixai.fs0.service;

import com.geopetrolitixai.fs0.domain.Asset;
import com.geopetrolitixai.fs0.domain.Facility;
import com.geopetrolitixai.fs0.domain.Pipeline;
import com.geopetrolitixai.fs0.domain.Well;
import com.geopetrolitixai.fs0.dto.FrameDtos;
import com.geopetrolitixai.fs0.dto.FrameDtos.*;
import com.geopetrolitixai.fs0.repository.*;
import com.geopetrolitixai.fs0.tdengine.TdengineCircuitBreaker;
import com.geopetrolitixai.fs0.tdengine.TdengineQueryService;
import com.geopetrolitixai.fs0.tdengine.TdengineUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class FrameService {

    private final AssetRepository assets;
    private final WellRepository wells;
    private final FacilityRepository facilities;
    private final PipelineRepository pipelines;
    private final TdengineQueryService tdengine;
    private final TdengineCircuitBreaker breaker;

    public FrameService(AssetRepository assets, WellRepository wells,
                        FacilityRepository facilities, PipelineRepository pipelines,
                        TdengineQueryService tdengine, TdengineCircuitBreaker breaker) {
        this.assets = assets;
        this.wells = wells;
        this.facilities = facilities;
        this.pipelines = pipelines;
        this.tdengine = tdengine;
        this.breaker = breaker;
    }

    public FrameResponse build(UUID assetId, OffsetDateTime from, OffsetDateTime to) {
        return build(assetId, from, to, false);
    }

    public FrameResponse build(UUID assetId, OffsetDateTime from, OffsetDateTime to, boolean skipSeries) {
        Asset asset = assets.findById(assetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset not found"));

        OffsetDateTime toActual = to != null ? to : OffsetDateTime.now();
        OffsetDateTime fromActual = from != null ? from : toActual.minusDays(30);

        List<Well> assetWells = wells.findByAssetId(assetId);
        List<Facility> assetFacilities = facilities.findByAssetId(assetId);
        List<Pipeline> assetPipelines = pipelines.findByAssetId(assetId);

        List<SeriesDto> series;
        if (skipSeries) {
            series = List.of();
        } else {
            try {
                series = breaker.call(() -> {
                    try {
                        return tdengine.queryProduction(assetId.toString(), assetWells, fromActual, toActual);
                    } catch (SQLException e) {
                        throw new TdengineUnavailableException("query failed", e);
                    }
                });
            } catch (TdengineCircuitBreaker.CircuitOpenException e) {
                throw new TdengineUnavailableException("circuit open", e);
            }
        }

        List<FrameDtos.Node> nodes = new ArrayList<>();
        for (Well w : assetWells) {
            nodes.add(new FrameDtos.Node(
                    w.getId().toString(), "well", w.getName(),
                    toDouble(w.getPositionRelX()), toDouble(w.getPositionRelY()), 0,
                    w.getDepth() != null ? w.getDepth().doubleValue() : null));
        }
        for (Facility f : facilities.findByAssetIdWithType(assetId)) {
            nodes.add(new FrameDtos.Node(
                    f.getId().toString(), f.getFacilityType().getCode(), f.getName(),
                    toDouble(f.getPositionRelX()), toDouble(f.getPositionRelY()), 0,
                    null));
        }

        Geometry geom = new Geometry(
                nodes,
                assetPipelines.stream().map(p -> new PipelineGeom(
                        p.getId().toString(), p.getFromNodeId(), p.getToNodeId(),
                        p.getPhase() == null ? "mixed" : p.getPhase()
                )).toList()
        );

        return new FrameResponse(
                assetId,
                fromActual,
                toActual,
                "json",
                List.of("surface", "subsurface", "production_intelligence"),
                geom,
                series
        );
    }

    private static double toDouble(java.math.BigDecimal bd) {
        return bd == null ? 0.0 : bd.doubleValue();
    }
}