package com.geopetrolitixai.fs0.security;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    private final JwtEncoder encoder;
    private final String issuer;

    public JwtService(
            @Value("${fs0.jwt.private-key}") Resource privateKeyResource,
            @Value("${fs0.jwt.public-key}") Resource publicKeyResource,
            @Value("${fs0.jwt.issuer}") String issuer) throws Exception {

        RSAPrivateKey privateKey = loadPrivateKey(privateKeyResource);
        RSAPublicKey  publicKey  = loadPublicKey(publicKeyResource);

        RSAKey rsaKey = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID(UUID.randomUUID().toString())
                .build();

        this.encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(rsaKey)));
        this.issuer = issuer;
    }

    public String issue(Long userId, UUID tenantId, String email, java.util.List<String> roles) {
        return issue(userId.toString(), tenantId, email, roles);
    }

    public String issue(String subject, UUID tenantId, String email, java.util.List<String> roles) {
        java.time.Instant now = java.time.Instant.now();
        org.springframework.security.oauth2.jwt.JwtClaimsSet claims =
                org.springframework.security.oauth2.jwt.JwtClaimsSet.builder()
                        .issuer(issuer)
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(3600))
                        .subject(subject)
                        .claim("tid", tenantId.toString())
                        .claim("email", email)
                        .claim("roles", roles)
                        .build();
        return encoder.encode(
                org.springframework.security.oauth2.jwt.JwtEncoderParameters.from(claims)
        ).getTokenValue();
    }
    
    private static RSAPrivateKey loadPrivateKey(Resource r) throws Exception {
        String pem = new String(r.getInputStream().readAllBytes())
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        byte[] decoded = Base64.getDecoder().decode(pem);
        return (RSAPrivateKey) KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }

    private static RSAPublicKey loadPublicKey(Resource r) throws Exception {
        String pem = new String(r.getInputStream().readAllBytes())
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
        byte[] decoded = Base64.getDecoder().decode(pem);
        return (RSAPublicKey) KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(decoded));
    }
}