package com.linktrack.linktrack.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory inactivity tracker used when Redis is disabled.
 */
@Service
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "false", matchIfMissing = true)
public class InMemorySessionActivityService implements SessionActivityService {

    private record ActivityEntry(Instant expiresAt) {}

    private final Map<String, ActivityEntry> activeSessions = new ConcurrentHashMap<>();

    @Override
    public void recordSession(String tokenId, long idleTimeoutMs) {
        if (tokenId == null || tokenId.isBlank() || idleTimeoutMs <= 0) {
            return;
        }
        activeSessions.put(tokenId, new ActivityEntry(Instant.now().plusMillis(idleTimeoutMs)));
    }

    @Override
    public boolean touchIfActive(String tokenId, Instant issuedAt, long idleTimeoutMs) {
        if (idleTimeoutMs <= 0) {
            return true;
        }
        if (tokenId == null || tokenId.isBlank()) {
            return false;
        }

        Instant now = Instant.now();
        ActivityEntry existing = activeSessions.get(tokenId);
        if (existing == null) {
            if (issuedAt == null || !issuedAt.plusMillis(idleTimeoutMs).isAfter(now)) {
                return false;
            }
            activeSessions.put(tokenId, new ActivityEntry(now.plusMillis(idleTimeoutMs)));
            return true;
        }

        if (!existing.expiresAt().isAfter(now)) {
            activeSessions.remove(tokenId);
            return false;
        }

        activeSessions.put(tokenId, new ActivityEntry(now.plusMillis(idleTimeoutMs)));
        return true;
    }

    @Override
    public void invalidateSession(String tokenId) {
        if (tokenId != null) {
            activeSessions.remove(tokenId);
        }
    }

    @Scheduled(fixedDelay = 300_000)
    void purgeIdleSessions() {
        Instant now = Instant.now();
        activeSessions.entrySet().removeIf(entry -> !entry.getValue().expiresAt().isAfter(now));
    }
}
