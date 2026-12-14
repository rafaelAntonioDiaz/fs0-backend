package com.geopetrolitixai.fs0.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class FrameDtos {
    private FrameDtos() {}

    public record Point(long ts, double value) {}

    public record SeriesDto(
            String wellId,
            String wellName,
            String metric,      // oil_bbl | gas_mscf | water_bbl
            String unit,        // bbl | mscf
            List<Point> points
    ) {}

    public record PipelineGeom(
            String id, String fromId, String toId, String phase
    ) {}

    public record Node(
            String id, String kind, String name,
            double x, double y, double z,
            Double depth
    ) {}

    public record Geometry(
            List<Node> nodes,
            List<PipelineGeom> pipelines
    ) {}

    public record FrameResponse(
            UUID assetId,
            OffsetDateTime from,
            OffsetDateTime to,
            String format,
            List<String> layers,
            Geometry geometry,
            List<SeriesDto> series
    ) {}

}