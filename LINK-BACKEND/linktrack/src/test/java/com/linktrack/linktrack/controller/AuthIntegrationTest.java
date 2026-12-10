package com.linktrack.linktrack.controller;

import com.linktrack.linktrack.config.AppProperties;
import com.linktrack.linktrack.dto.auth.ChangePasswordRequest;
import com.linktrack.linktrack.dto.auth.LoginRequest;
import com.linktrack.linktrack.dto.auth.RegisterRequest;
import com.linktrack.linktrack.entity.Role;
import com.linktrack.linktrack.entity.User;
import com.linktrack.linktrack.repository.ClickAnalyticsRepository;
import com.linktrack.linktrack.repository.UrlRepository;
import com.linktrack.linktrack.repository.UserRepository;
import com.linktrack.linktrack.security.JwtService;
import com.linktrack.linktrack.security.UserPrincipal;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClickAnalyticsRepository clickAnalyticsRepository;

    @Autowired
    private UrlRepository urlRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AppProperties appProperties;

    @BeforeEach
    void cleanDatabase() {
        clickAnalyticsRepository.deleteAll();
        urlRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void shouldRegisterLoginAccessProfileChangePasswordAndLogout() throws Exception {
        RegisterRequest register = RegisterRequest.builder()
                .name("Jane Doe")
                .email("Jane@Example.com")
                .password("StrongPass123!")
                .build();

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.email").value("jane@example.com"))
                .andExpect(jsonPath("$.data.user.password").doesNotExist())
                .andReturn();

        User saved = userRepository.findByEmailIgnoreCase("jane@example.com").orElseThrow();
        assertThat(saved.getPassword()).startsWith("$2");
        assertThat(saved.getPassword()).isNotEqualTo("StrongPass123!");

        // Duplicate registration returns generic 400 without confirming account existence
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unable to complete registration. Please check your details or sign in."));

        // Login with valid credentials
        LoginRequest login = new LoginRequest("jane@example.com", "StrongPass123!");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginJson.path("data").path("accessToken").asString();

        // Second active session (simulates stolen/other-device token)
        MvcResult secondLoginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();
        String otherSessionToken = objectMapper.readTree(secondLoginResult.getResponse().getContentAsString())
                .path("data").path("accessToken").asString();

        // /me without token -> 401
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        // /me with invalid token -> 401
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid authentication token"));

        // /me with valid token -> 200
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("jane@example.com"))
                .andExpect(jsonPath("$.data.name").value("Jane Doe"));

        // Change password invalidates all existing sessions via tokenVersion increment and returns fresh token
        ChangePasswordRequest changeReq = new ChangePasswordRequest("StrongPass123!", "NewerStrongPass456!");
        MvcResult changePwdResult = mockMvc.perform(post("/api/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(changeReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();
        String refreshedToken = objectMapper.readTree(changePwdResult.getResponse().getContentAsString())
                .path("data").path("accessToken").asString();

        // Refreshed token for current session stays valid while old/other tokens are rejected
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + refreshedToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherSessionToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Session has been invalidated. Please sign in again."));

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());

        // Old password rejected
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isUnauthorized());

        // Re-login with new password and verify logout revokes token
        LoginRequest newLogin = new LoginRequest("jane@example.com", "NewerStrongPass456!");
        MvcResult newLoginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newLogin)))
                .andExpect(status().isOk())
                .andReturn();
        String freshToken = objectMapper.readTree(newLoginResult.getResponse().getContentAsString())
                .path("data").path("accessToken").asString();

        mockMvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + freshToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + freshToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Session token has been logged out"));
    }

    @Test
    void shouldRejectExpiredTokenAndInvalidRegistrationInput() throws Exception {
        String expiredJwt = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject("expired@example.com")
                .claim("uid", 999L)
                .claim("role", Role.USER.name())
                .issuedAt(Date.from(Instant.now().minusSeconds(3600)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(appProperties.getJwt().getSecret())))
                .compact();

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredJwt))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication token has expired"));

        RegisterRequest invalid = RegisterRequest.builder()
                .name("A")
                .email("invalid-email")
                .password("short")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.name").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists());
    }

    @Test
    void shouldRejectTokenFromPreviousServerBootOrIdleSession() throws Exception {
        String previousBootToken = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject("oldboot@example.com")
                .claim("uid", 1L)
                .claim("role", Role.USER.name())
                .claim("bid", UUID.randomUUID().toString())
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(3600)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(appProperties.getJwt().getSecret())))
                .compact();

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + previousBootToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Session expired because the server restarted"));
    }
}
