package com.linktrack.linktrack.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * Distributed inactivity tracker backed by sliding-TTL Redis keys.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true")
public class RedisSessionActivityService implements SessionActivityService {

    private static final String KEY_PREFIX = "linktrack:activity:";

    private final StringRedisTemplate redisTemplate;

    @Override
    public void recordSession(String tokenId, long idleTimeoutMs) {
        if (tokenId == null || tokenId.isBlank() || idleTimeoutMs <= 0) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(KEY_PREFIX + tokenId, "1", Duration.ofMillis(idleTimeoutMs));
        } catch (Exception ex) {
            log.warn("Redis session activity write failed for jti={}: {}", tokenId, ex.getMessage());
        }
    }

    @Override
    public boolean touchIfActive(String tokenId, Instant issuedAt, long idleTimeoutMs) {
        if (idleTimeoutMs <= 0) {
            return true;
        }
        if (tokenId == null || tokenId.isBlank()) {
            return false;
        }
        String key = KEY_PREFIX + tokenId;
        try {
            Boolean exists = redisTemplate.hasKey(key);
            if (Boolean.TRUE.equals(exists)) {
                redisTemplate.expire(key, Duration.ofMillis(idleTimeoutMs));
                return true;
            }
            if (issuedAt != null && issuedAt.plusMillis(idleTimeoutMs).isAfter(Instant.now())) {
                redisTemplate.opsForValue().set(key, "1", Duration.ofMillis(idleTimeoutMs));
                return true;
            }
            return false;
        } catch (Exception ex) {
            log.error("Redis session activity check failed (failing closed) for jti={}: {}", tokenId, ex.getMessage());
            return false;
        }
    }

    @Override
    public void invalidateSession(String tokenId) {
        if (tokenId == null || tokenId.isBlank()) {
            return;
        }
        try {
            redisTemplate.delete(KEY_PREFIX + tokenId);
        } catch (Exception ex) {
            log.warn("Redis session activity delete failed for jti={}: {}", tokenId, ex.getMessage());
        }
    }
}
