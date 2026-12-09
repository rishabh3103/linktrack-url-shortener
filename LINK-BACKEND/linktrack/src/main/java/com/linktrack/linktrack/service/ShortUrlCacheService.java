package com.linktrack.linktrack.service;

import java.time.Instant;
import java.util.Optional;

/**
 * Caches active short code redirect metadata to avoid repeated database reads on hot links.
 */
public interface ShortUrlCacheService {

    record CachedShortUrl(
            Long id,
            String shortCode,
            String originalUrl,
            boolean active,
            Instant expiresAt
    ) {
        public boolean isExpiredAt(Instant now) {
            return expiresAt != null && !expiresAt.isAfter(now);
        }
    }

    Optional<CachedShortUrl> get(String shortCode);

    void put(CachedShortUrl entry);

    void evict(String shortCode);
}
