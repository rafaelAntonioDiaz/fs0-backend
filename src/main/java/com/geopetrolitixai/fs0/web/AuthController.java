package com.geopetrolitixai.fs0.web;

import com.geopetrolitixai.fs0.domain.User;
import com.geopetrolitixai.fs0.dto.LoginRequest;
import com.geopetrolitixai.fs0.dto.LoginResponse;
import com.geopetrolitixai.fs0.repository.UserRepository;
import com.geopetrolitixai.fs0.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UserRepository users,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody @Valid LoginRequest req) {
        if (req.tenantId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "tenantId is required in FS-0 pilot");
        }

        User user = users.findByTenantIdAndEmail(req.tenantId(), req.email())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        String token = jwtService.issue(
                user.getId(),
                user.getTenant().getId(),
                user.getEmail(),
                user.getRoles()
        );

        return ResponseEntity.ok(new LoginResponse(token, "Bearer", 3600));
    }
}