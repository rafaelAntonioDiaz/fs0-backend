package com.geopetrolitixai.fs0.web;

import com.geopetrolitixai.fs0.dto.FrameDtos.FrameResponse;
import com.geopetrolitixai.fs0.service.FrameService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/visualization")
public class FrameController {

    private final FrameService frameService;

    public FrameController(FrameService frameService) {
        this.frameService = frameService;
    }

    @GetMapping("/frames")
    public FrameResponse frames(
            @RequestParam(name = "asset_id", required = true) UUID assetId,
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(name = "format", required = false, defaultValue = "json") String format) {

        return frameService.build(assetId, from, to);
    }
}