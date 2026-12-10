package com.linktrack.linktrack.security;

import com.linktrack.linktrack.exception.RateLimitExceededException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Distributed fixed-window rate limiter backed by Redis atomic counters.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true")
public class RedisRateLimiterService implements RateLimiterService {

    private static final String KEY_PREFIX = "linktrack:ratelimit:";

    private final StringRedisTemplate redisTemplate;

    @Override
    public void checkRateLimit(String bucket, String key, int maxRequests, int windowSeconds) {
        if (maxRequests <= 0 || windowSeconds <= 0) {
            return;
        }
        String redisKey = KEY_PREFIX + bucket + ":" + key;
        Long count;
        try {
            count = redisTemplate.opsForValue().increment(redisKey);
            if (count != null && count == 1L) {
                redisTemplate.expire(redisKey, Duration.ofSeconds(windowSeconds));
            }
        } catch (Exception ex) {
            if ("url:redirect".equals(bucket)) {
                log.warn("Redis rate limiter unavailable for redirect bucket (failing open): {}", ex.getMessage());
                return;
            }
            log.error("Redis rate limiter error (failing closed) for key={}: {}", redisKey, ex.getMessage());
            throw new RateLimitExceededException("Rate limit check temporarily unavailable. Please try again.");
        }

        if (count != null && count > maxRequests) {
            throw new RateLimitExceededException("Rate limit exceeded. Please wait before trying again.");
        }
    }
}
