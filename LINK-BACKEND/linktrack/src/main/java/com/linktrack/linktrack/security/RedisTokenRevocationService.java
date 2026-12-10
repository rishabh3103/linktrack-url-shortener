package com.linktrack.linktrack.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * Distributed JWT revocation store backed by Redis TTL keys.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true")
public class RedisTokenRevocationService implements TokenRevocationService {

    private static final String KEY_PREFIX = "linktrack:revoked:";

    private final StringRedisTemplate redisTemplate;

    @Override
    public void revokeToken(String tokenId, Instant expiresAt) {
        if (tokenId == null || tokenId.isBlank() || expiresAt == null) {
            return;
        }
        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (ttl.isNegative() || ttl.isZero()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(KEY_PREFIX + tokenId, "1", ttl);
        } catch (Exception ex) {
            log.warn("Redis token revocation write failed for jti={}: {}", tokenId, ex.getMessage());
        }
    }

    @Override
    public boolean isTokenRevoked(String tokenId) {
        if (tokenId == null || tokenId.isBlank()) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + tokenId));
        } catch (Exception ex) {
            log.error("Redis token revocation check failed (failing closed) for jti={}: {}", tokenId, ex.getMessage());
            return true;
        }
    }
}
