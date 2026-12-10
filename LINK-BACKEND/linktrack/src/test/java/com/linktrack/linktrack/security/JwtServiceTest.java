package com.linktrack.linktrack.security;

import com.linktrack.linktrack.config.AppProperties;
import com.linktrack.linktrack.entity.Role;
import com.linktrack.linktrack.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String STRONG_BASE64_SECRET =
            Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef0123456789abcdef".getBytes());

    @Test
    void shouldRejectMissingOrWeakSecretsOnInit() {
        AppProperties missingProps = new AppProperties();
        missingProps.getJwt().setSecret("");
        JwtService missingService = new JwtService(missingProps);
        assertThatThrownBy(missingService::init)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");

        AppProperties weakProps = new AppProperties();
        weakProps.getJwt().setSecret("too-short-secret");
        JwtService weakService = new JwtService(weakProps);
        assertThatThrownBy(weakService::init)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    void shouldGenerateParseAndRejectExpiredOrTamperedTokens() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret(STRONG_BASE64_SECRET);
        props.getJwt().setExpirationMs(60_000L);

        JwtService jwtService = new JwtService(props);
        jwtService.init();

        UserPrincipal principal = new UserPrincipal(User.builder()
                .id(42L)
                .name("Alice")
                .email("alice@example.com")
                .password("$2a$12$hash")
                .role(Role.USER)
                .createdAt(Instant.now())
                .build());

        String token = jwtService.generateToken(principal);
        Claims claims = jwtService.parseClaims(token);

        assertThat(jwtService.extractEmail(claims)).isEqualTo("alice@example.com");
        assertThat(jwtService.extractTokenId(claims)).isNotBlank();
        assertThat(jwtService.isCurrentBootInstance(claims)).isTrue();
        assertThat(jwtService.extractTokenVersion(claims)).isEqualTo(0L);
        assertThat(claims.get("uid", Number.class).longValue()).isEqualTo(42L);
        assertThat(claims.get("role", String.class)).isEqualTo("USER");

        // A freshly initialized JwtService (simulating server restart in single-instance mode) rejects prior boot tokens
        JwtService restartedService = new JwtService(props);
        restartedService.init();
        Claims parsedAfterRestart = restartedService.parseClaims(token);
        assertThat(restartedService.isCurrentBootInstance(parsedAfterRestart)).isFalse();

        // In Redis multi-instance mode, sibling instances accept tokens from peer instances
        AppProperties redisProps = new AppProperties();
        redisProps.getJwt().setSecret(STRONG_BASE64_SECRET);
        redisProps.getJwt().setExpirationMs(60_000L);
        redisProps.getRedis().setEnabled(true);
        JwtService peerNodeService = new JwtService(redisProps);
        peerNodeService.init();
        assertThat(peerNodeService.isCurrentBootInstance(parsedAfterRestart)).isTrue();

        assertThatThrownBy(() -> jwtService.parseClaims(token + "tamper"))
                .isInstanceOf(JwtException.class);

        AppProperties expiredProps = new AppProperties();
        expiredProps.getJwt().setSecret(STRONG_BASE64_SECRET);
        expiredProps.getJwt().setExpirationMs(-10_000L);
        JwtService expiredGenerator = new JwtService(expiredProps);
        expiredGenerator.init();

        String expiredToken = expiredGenerator.generateToken(principal);
        assertThatThrownBy(() -> jwtService.parseClaims(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }
}
