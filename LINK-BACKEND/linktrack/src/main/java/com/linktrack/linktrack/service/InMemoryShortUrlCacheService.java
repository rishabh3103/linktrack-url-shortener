package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory redirect cache used when Redis is disabled.
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "false", matchIfMissing = true)
public class InMemoryShortUrlCacheService implements ShortUrlCacheService {

    private record TimedEntry(CachedShortUrl value, Instant cacheExpiresAt) {}

    private final AppProperties appProperties;
    private final Map<String, TimedEntry> cache = new ConcurrentHashMap<>();

    @Override
    public Optional<CachedShortUrl> get(String shortCode) {
        TimedEntry entry = cache.get(shortCode);
        if (entry == null) {
            return Optional.empty();
        }
        if (!entry.cacheExpiresAt().isAfter(Instant.now())) {
            cache.remove(shortCode);
            return Optional.empty();
        }
        return Optional.of(entry.value());
    }

    @Override
    public void put(CachedShortUrl value) {
        long ttlSeconds = Math.max(10L, appProperties.getCache().getRedirectTtlSeconds());
        cache.put(value.shortCode(), new TimedEntry(value, Instant.now().plusSeconds(ttlSeconds)));
    }

    @Override
    public void evict(String shortCode) {
        if (shortCode != null) {
            cache.remove(shortCode);
        }
    }

    @Scheduled(fixedDelay = 300_000)
    void cleanupExpiredEntries() {
        Instant now = Instant.now();
        cache.entrySet().removeIf(entry -> !entry.getValue().cacheExpiresAt().isAfter(now));
    }
}
