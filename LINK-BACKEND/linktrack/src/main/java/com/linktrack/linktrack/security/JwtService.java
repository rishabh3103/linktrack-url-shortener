package com.linktrack.linktrack.security;

import com.linktrack.linktrack.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Generates and validates signed HMAC-SHA JWT tokens for stateless API authentication.
 */
@Service
@RequiredArgsConstructor
public class JwtService {

    private static final int MIN_SECRET_BYTES = 32;

    private final AppProperties appProperties;
    private SecretKey signingKey;

    @PostConstruct
    void init() {
        String rawSecret = appProperties.getJwt().getSecret();
        if (rawSecret == null || rawSecret.isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET must be configured via environment variable or local configuration (minimum 32 bytes)"
            );
        }

        byte[] keyBytes = decodeSecret(rawSecret.trim());
        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET is too weak: must decode to at least 32 bytes (256 bits)"
            );
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(UserPrincipal principal) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(appProperties.getJwt().getExpirationMs());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(principal.getEmail())
                .claim("uid", principal.getId())
                .claim("role", principal.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractEmail(Claims claims) {
        return claims.getSubject();
    }

    public String extractTokenId(Claims claims) {
        return claims.getId();
    }

    public Instant extractExpiration(Claims claims) {
        Date expiration = claims.getExpiration();
        return expiration != null ? expiration.toInstant() : Instant.now();
    }

    public long getExpirationMs() {
        return appProperties.getJwt().getExpirationMs();
    }

    private byte[] decodeSecret(String secret) {
        try {
            byte[] decoded = Decoders.BASE64.decode(secret);
            if (decoded.length >= MIN_SECRET_BYTES) {
                return decoded;
            }
        } catch (DecodingException | IllegalArgumentException ignored) {
            // Fall back to raw UTF-8 bytes when secret is not Base64-encoded.
        }
        return secret.getBytes(StandardCharsets.UTF_8);
    }
}
