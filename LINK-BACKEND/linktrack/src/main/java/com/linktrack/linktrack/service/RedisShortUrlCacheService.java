package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Optional;

/**
 * Redis-backed redirect cache for high-throughput short code resolution.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true")
public class RedisShortUrlCacheService implements ShortUrlCacheService {

    private static final String KEY_PREFIX = "linktrack:short:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final AppProperties appProperties;

    @Override
    public Optional<CachedShortUrl> get(String shortCode) {
        try {
            String json = redisTemplate.opsForValue().get(KEY_PREFIX + shortCode);
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, CachedShortUrl.class));
        } catch (Exception ex) {
            log.warn("Redis read failed for shortCode={}: {}", shortCode, ex.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public void put(CachedShortUrl entry) {
        try {
            long ttlSeconds = Math.max(10L, appProperties.getCache().getRedirectTtlSeconds());
            String json = objectMapper.writeValueAsString(entry);
            redisTemplate.opsForValue().set(KEY_PREFIX + entry.shortCode(), json, Duration.ofSeconds(ttlSeconds));
        } catch (Exception ex) {
            log.warn("Redis write failed for shortCode={}: {}", entry.shortCode(), ex.getMessage());
        }
    }

    @Override
    public void evict(String shortCode) {
        if (shortCode == null) {
            return;
        }
        try {
            redisTemplate.delete(KEY_PREFIX + shortCode);
        } catch (Exception ex) {
            log.warn("Redis eviction failed for shortCode={}: {}", shortCode, ex.getMessage());
        }
    }
}
