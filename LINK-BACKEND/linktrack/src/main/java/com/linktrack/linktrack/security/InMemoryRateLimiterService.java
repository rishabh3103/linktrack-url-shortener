package com.linktrack.linktrack.security;

import com.linktrack.linktrack.exception.RateLimitExceededException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed-window in-memory rate limiter used when Redis is not enabled.
 */
@Service
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "false", matchIfMissing = true)
public class InMemoryRateLimiterService implements RateLimiterService {

    private static final class WindowCounter {
        private volatile Instant windowStart;
        private final AtomicInteger count = new AtomicInteger(0);

        private WindowCounter(Instant windowStart) {
            this.windowStart = windowStart;
        }
    }

    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    @Override
    public void checkRateLimit(String bucket, String key, int maxRequests, int windowSeconds) {
        if (maxRequests <= 0 || windowSeconds <= 0) {
            return;
        }
        String compositeKey = bucket + ":" + key;
        Instant now = Instant.now();

        WindowCounter counter = counters.computeIfAbsent(compositeKey, k -> new WindowCounter(now));
        synchronized (counter) {
            if (!counter.windowStart.plusSeconds(windowSeconds).isAfter(now)) {
                counter.windowStart = now;
                counter.count.set(0);
            }
            int current = counter.count.incrementAndGet();
            if (current > maxRequests) {
                throw new RateLimitExceededException(
                        "Rate limit exceeded. Please wait before trying again."
                );
            }
        }
    }

    @Scheduled(fixedDelay = 300_000)
    void cleanupStaleCounters() {
        Instant cutoff = Instant.now().minusSeconds(600);
        counters.entrySet().removeIf(entry -> entry.getValue().windowStart.isBefore(cutoff));
    }
}
