package com.linktrack.linktrack.security;

import com.linktrack.linktrack.exception.RateLimitExceededException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisRateLimiterServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Test
    void shouldIncrementSetExpiryAndEnforceLimit() {
        RedisRateLimiterService limiter = new RedisRateLimiterService(redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment("linktrack:ratelimit:url:create:user:1"))
                .thenReturn(1L, 2L, 3L);

        assertThatCode(() -> limiter.checkRateLimit("url:create", "user:1", 2, 60))
                .doesNotThrowAnyException();
        verify(redisTemplate).expire("linktrack:ratelimit:url:create:user:1", Duration.ofSeconds(60));

        assertThatCode(() -> limiter.checkRateLimit("url:create", "user:1", 2, 60))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> limiter.checkRateLimit("url:create", "user:1", 2, 60))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void shouldFailClosedForAuthAndFailOpenForRedirectWhenRedisErrors() {
        RedisRateLimiterService limiter = new RedisRateLimiterService(redisTemplate);
        when(redisTemplate.opsForValue()).thenThrow(new RuntimeException("Redis down"));

        assertThatThrownBy(() -> limiter.checkRateLimit("auth:login", "127.0.0.1", 10, 60))
                .isInstanceOf(RateLimitExceededException.class);

        assertThatCode(() -> limiter.checkRateLimit("url:redirect", "127.0.0.1", 120, 60))
                .doesNotThrowAnyException();
    }
}
