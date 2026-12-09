package com.linktrack.linktrack.security;

import com.linktrack.linktrack.exception.RateLimitExceededException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryRateLimiterServiceTest {

    @Test
    void shouldAllowWithinLimitAndThrowWhenExceeded() {
        InMemoryRateLimiterService limiter = new InMemoryRateLimiterService();

        assertThatCode(() -> {
            limiter.checkRateLimit("auth:login", "127.0.0.1", 3, 60);
            limiter.checkRateLimit("auth:login", "127.0.0.1", 3, 60);
            limiter.checkRateLimit("auth:login", "127.0.0.1", 3, 60);
        }).doesNotThrowAnyException();

        assertThatThrownBy(() -> limiter.checkRateLimit("auth:login", "127.0.0.1", 3, 60))
                .isInstanceOf(RateLimitExceededException.class);

        // Separate key remains unaffected
        assertThatCode(() -> limiter.checkRateLimit("auth:login", "10.0.0.2", 3, 60))
                .doesNotThrowAnyException();
    }
}
