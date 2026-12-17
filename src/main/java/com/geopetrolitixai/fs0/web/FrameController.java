package com.geopetrolitixai.fs0.web;

import tools.jackson.databind.ObjectMapper;
import com.geopetrolitixai.fs0.arrow.ArrowFrameEncoder;
import com.geopetrolitixai.fs0.dto.FrameDtos.FrameResponse;
import com.geopetrolitixai.fs0.service.FrameService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/visualization")
public class FrameController {

    public static final String ARROW_MIME = "application/vnd.apache.arrow.stream";

    private final FrameService frameService;
    private final ObjectMapper objectMapper;

    public FrameController(FrameService frameService, ObjectMapper objectMapper) {
        this.frameService = frameService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/frames")
    public ResponseEntity<?> frames(
            @RequestParam(name = "asset_id") UUID assetId,
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(name = "skipSeries", defaultValue = "false") boolean skipSeries,
            @RequestHeader(value = "Accept", required = false,
                    defaultValue = MediaType.APPLICATION_JSON_VALUE) String accept)
            throws IOException {

        FrameResponse resp = frameService.build(assetId, from, to, skipSeries);

        if (accept != null && accept.contains(ARROW_MIME)) {
            return arrowResponse(resp);
        }
        return ResponseEntity.ok(resp);
    }

    private ResponseEntity<byte[]> arrowResponse(FrameResponse full) throws IOException {
        byte[] arrow = ArrowFrameEncoder.encode(full.series());

        String geomJson  = objectMapper.writeValueAsString(full.geometry());
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("assetId", full.assetId().toString());
        meta.put("from", full.from().toString());
        meta.put("to", full.to().toString());
        meta.put("layers", full.layers());
        meta.put("format", "arrow");
        String metaJson = objectMapper.writeValueAsString(meta);

        Base64.Encoder b64 = Base64.getEncoder();
        String geomHeader = b64.encodeToString(geomJson.getBytes(StandardCharsets.UTF_8));
        String metaHeader = b64.encodeToString(metaJson.getBytes(StandardCharsets.UTF_8));

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(ARROW_MIME))
                .header("X-FS0-Geometry", geomHeader)
                .header("X-FS0-Metadata", metaHeader)
                .header("Access-Control-Expose-Headers", "X-FS0-Geometry, X-FS0-Metadata")
                .body(arrow);
    }
}