package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisShortUrlCacheServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldPutGetAndEvictCachedShortUrls() {
        AppProperties props = new AppProperties();
        props.getCache().setRedirectTtlSeconds(120L);
        RedisShortUrlCacheService service = new RedisShortUrlCacheService(redisTemplate, objectMapper, props);

        ShortUrlCacheService.CachedShortUrl entry = new ShortUrlCacheService.CachedShortUrl(
                10L, "abc123", "https://example.com", true, Instant.parse("2030-01-01T00:00:00Z")
        );
        String json = objectMapper.writeValueAsString(entry);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("linktrack:short:abc123")).thenReturn(json);

        service.put(entry);
        verify(valueOperations).set(eq("linktrack:short:abc123"), eq(json), eq(Duration.ofSeconds(120L)));

        Optional<ShortUrlCacheService.CachedShortUrl> found = service.get("abc123");
        assertThat(found).isPresent();
        assertThat(found.get().originalUrl()).isEqualTo("https://example.com");

        service.evict("abc123");
        verify(redisTemplate).delete("linktrack:short:abc123");
    }
}
