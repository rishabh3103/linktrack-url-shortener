package com.linktrack.linktrack.security;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class InMemorySessionActivityServiceTest {

    @Test
    void shouldRefreshActiveSessionAndRejectIdleExpiredSession() {
        InMemorySessionActivityService service = new InMemorySessionActivityService();

        service.recordSession("jti-active", 60_000L);
        assertThat(service.touchIfActive("jti-active", Instant.now(), 60_000L)).isTrue();

        assertThat(service.touchIfActive("jti-old", Instant.now().minusSeconds(120), 60_000L)).isFalse();

        service.invalidateSession("jti-active");
        assertThat(service.touchIfActive("jti-active", Instant.now().minusSeconds(120), 60_000L)).isFalse();
    }
}
