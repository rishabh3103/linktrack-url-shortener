package com.linktrack.linktrack.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisTokenRevocationServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Test
    void shouldFailClosedWhenRedisCheckErrors() {
        RedisTokenRevocationService service = new RedisTokenRevocationService(redisTemplate);
        when(redisTemplate.hasKey("linktrack:revoked:jti-1")).thenThrow(new RuntimeException("Redis down"));

        assertThat(service.isTokenRevoked("jti-1")).isTrue();
    }
}
