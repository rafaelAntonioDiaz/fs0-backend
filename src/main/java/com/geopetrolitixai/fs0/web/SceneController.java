package com.geopetrolitixai.fs0.web;

import com.geopetrolitixai.fs0.dto.SceneDtos.*;
import com.geopetrolitixai.fs0.service.SceneService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/scenes")
public class SceneController {

    private final SceneService sceneService;

    public SceneController(SceneService sceneService) {
        this.sceneService = sceneService;
    }

    @PostMapping
    public SceneResponse create(@RequestBody CreateSceneRequest req,
                                @AuthenticationPrincipal Jwt jwt) {
        UUID tenantId = UUID.fromString(jwt.getClaimAsString("tid"));
        return sceneService.create(tenantId, req);
    }

    @GetMapping("/{id}")
    public SceneResponse get(@PathVariable("id") UUID id) {
        return sceneService.get(id);
    }

    @PostMapping("/{id}/share")
    public ShareResponse share(@PathVariable("id") UUID id,
                               @RequestBody(required = false) ShareRequest req) {
        return sceneService.share(id, req);
    }

    /** Endpoint público: sin JWT. El token es la autenticación. */
    @GetMapping("/shared/{token}")
    public ResponseEntity<SceneResponse> getShared(@PathVariable("token") String token) {
        return sceneService.getShared(token)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}/share/{tokenId}")
    public void revoke(@PathVariable("id") UUID id,
                       @PathVariable("tokenId") Long tokenId) {
        sceneService.revoke(id, tokenId);
    }
}