package com.linktrack.linktrack.security;

/**
 * Enforces request rate limits per action bucket and client/user key.
 */
public interface RateLimiterService {

    void checkRateLimit(String bucket, String key, int maxRequests, int windowSeconds);
}
