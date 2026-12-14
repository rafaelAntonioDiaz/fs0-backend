package com.geopetrolitixai.fs0.web;

import com.geopetrolitixai.fs0.dto.SyntheticGenerateRequest;
import com.geopetrolitixai.fs0.dto.SyntheticGenerateResponse;
import com.geopetrolitixai.fs0.tdengine.SyntheticGeneratorService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/synthetic")
public class SyntheticController {

    private final SyntheticGeneratorService generator;

    public SyntheticController(SyntheticGeneratorService generator) {
        this.generator = generator;
    }

    @PostMapping("/generate")
    public SyntheticGenerateResponse generate(@RequestBody SyntheticGenerateRequest req) {
        try {
            return generator.generate(req);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }
}