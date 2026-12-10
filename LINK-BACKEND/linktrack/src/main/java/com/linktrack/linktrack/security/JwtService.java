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
    private static final String CLAIM_BOOT_ID = "bid";
    private static final String CLAIM_TOKEN_VERSION = "tv";

    private final AppProperties appProperties;
    private SecretKey signingKey;
    private String bootInstanceId;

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
        this.bootInstanceId = UUID.randomUUID().toString();
    }

    public String generateToken(UserPrincipal principal) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(appProperties.getJwt().getExpirationMs());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(principal.getEmail())
                .claim("uid", principal.getId())
                .claim("role", principal.getRole().name())
                .claim(CLAIM_TOKEN_VERSION, principal.getTokenVersion())
                .claim(CLAIM_BOOT_ID, bootInstanceId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    public boolean isCurrentBootInstance(Claims claims) {
        if (appProperties.getRedis().isEnabled() || !appProperties.getJwt().isInvalidateOnRestart()) {
            return true;
        }
        String tokenBootId = claims.get(CLAIM_BOOT_ID, String.class);
        return bootInstanceId != null && bootInstanceId.equals(tokenBootId);
    }

    public long extractTokenVersion(Claims claims) {
        Number version = claims.get(CLAIM_TOKEN_VERSION, Number.class);
        return version != null ? version.longValue() : -1L;
    }

    public Instant extractIssuedAt(Claims claims) {
        Date issuedAt = claims.getIssuedAt();
        return issuedAt != null ? issuedAt.toInstant() : Instant.now();
    }

    public long getIdleTimeoutMs() {
        return appProperties.getJwt().getIdleTimeoutMs();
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
