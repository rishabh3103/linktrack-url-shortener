package com.linktrack.linktrack.controller;

import com.linktrack.linktrack.dto.auth.LoginRequest;
import com.linktrack.linktrack.dto.auth.RegisterRequest;
import com.linktrack.linktrack.dto.url.CreateUrlRequest;
import com.linktrack.linktrack.dto.url.UpdateUrlRequest;
import com.linktrack.linktrack.dto.url.UrlStatusUpdateRequest;
import com.linktrack.linktrack.entity.Role;
import com.linktrack.linktrack.entity.Url;
import com.linktrack.linktrack.entity.User;
import com.linktrack.linktrack.repository.ClickAnalyticsRepository;
import com.linktrack.linktrack.repository.UrlRepository;
import com.linktrack.linktrack.repository.UserRepository;
import com.linktrack.linktrack.service.LinkExpirationScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UrlAndAnalyticsIntegrationTest {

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
    private LinkExpirationScheduler expirationScheduler;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String ownerToken;
    private String otherToken;

    @BeforeEach
    void setUp() throws Exception {
        clickAnalyticsRepository.deleteAll();
        urlRepository.deleteAll();
        userRepository.deleteAll();

        ownerToken = registerAndGetToken("Owner User", "owner@example.com");
        otherToken = registerAndGetToken("Other User", "other@example.com");
    }

    @Test
    void shouldCreateRedirectTrackAnalyticsGenerateQrAndEnforceOwnership() throws Exception {
        CreateUrlRequest createReq = CreateUrlRequest.builder()
                .originalUrl("https://example.com/products/electronics/smartphones")
                .customAlias("my-store")
                .title("Smartphone Store")
                .description("Summer campaign")
                .expiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
                .build();

        MvcResult createdResult = mockMvc.perform(post("/api/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.shortCode").value("my-store"))
                .andExpect(jsonPath("$.data.shortUrl").value("http://localhost:8080/my-store"))
                .andExpect(jsonPath("$.data.active").value(true))
                .andReturn();

        long urlId = objectMapper.readTree(createdResult.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Duplicate alias fails with 409
        mockMvc.perform(post("/api/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isConflict());

        // Dangerous URL scheme rejected with 400
        CreateUrlRequest badScheme = CreateUrlRequest.builder()
                .originalUrl("javascript:alert(1)")
                .build();
        mockMvc.perform(post("/api/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badScheme)))
                .andExpect(status().isBadRequest());

        // Other user cannot access or mutate owner's URL
        mockMvc.perform(get("/api/urls/" + urlId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        // Public redirect tracks click metadata
        mockMvc.perform(get("/my-store")
                        .with(req -> { req.setRemoteAddr("203.0.113.10"); return req; })
                        .header(HttpHeaders.USER_AGENT, "Mozilla/5.0 (Macintosh; Intel Mac OS X) Chrome/120.0.0.0 Safari/537.36")
                        .header(HttpHeaders.REFERER, "https://github.com/linktrack")
                        .header("CF-IPCountry", "IN"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "https://example.com/products/electronics/smartphones"));

        mockMvc.perform(get("/my-store")
                        .with(req -> { req.setRemoteAddr("203.0.113.10"); return req; })
                        .header(HttpHeaders.USER_AGENT, "Mozilla/5.0 (Macintosh; Intel Mac OS X) Chrome/120.0.0.0 Safari/537.36")
                        .header(HttpHeaders.REFERER, "https://github.com/linktrack/docs")
                        .header("CF-IPCountry", "IN"))
                .andExpect(status().isFound());

        mockMvc.perform(get("/my-store")
                        .with(req -> { req.setRemoteAddr("203.0.113.11"); return req; })
                        .header(HttpHeaders.USER_AGENT, "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0) Mobile/15E148 Safari/604.1"))
                .andExpect(status().isFound());

        // Per-URL analytics & privacy check (no raw IP in response)
        MvcResult analyticsRes = mockMvc.perform(get("/api/urls/" + urlId + "/analytics?range=7d")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalClicks").value(3))
                .andExpect(jsonPath("$.data.uniqueVisitors").value(2))
                .andExpect(jsonPath("$.data.clicksToday").value(3))
                .andExpect(jsonPath("$.data.referrers[0].label").value("github.com"))
                .andReturn();
        assertThat(analyticsRes.getResponse().getContentAsString()).doesNotContain("203.0.113");

        // Dashboard endpoints
        mockMvc.perform(get("/api/dashboard/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalLinks").value(1))
                .andExpect(jsonPath("$.data.activeLinks").value(1))
                .andExpect(jsonPath("$.data.totalClicks").value(3))
                .andExpect(jsonPath("$.data.clicksToday").value(3));

        mockMvc.perform(get("/api/dashboard/clicks?range=7d")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(7));

        mockMvc.perform(get("/api/dashboard/top-links")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].shortCode").value("my-store"));

        mockMvc.perform(get("/api/dashboard/browsers?range=7d")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        // QR code PNG endpoint
        mockMvc.perform(get("/api/urls/" + urlId + "/qr?download=true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_PNG_VALUE))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"linktrack-my-store.png\""));

        // Disable link blocks redirect with 410
        mockMvc.perform(patch("/api/urls/" + urlId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UrlStatusUpdateRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(get("/my-store"))
                .andExpect(status().isGone());

        // Re-enable and update metadata
        UpdateUrlRequest updateReq = UpdateUrlRequest.builder()
                .title("Updated Store")
                .active(true)
                .build();
        mockMvc.perform(put("/api/urls/" + urlId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Updated Store"));

        // Delete link soft-deletes without wiping analytics
        mockMvc.perform(delete("/api/urls/" + urlId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/my-store"))
                .andExpect(status().isGone());
        assertThat(clickAnalyticsRepository.countByUrlId(urlId)).isEqualTo(3L);
    }

    @Test
    void shouldAutoGenerateShortCodeAndDeactivateExpiredLinksViaScheduler() throws Exception {
        CreateUrlRequest autoReq = CreateUrlRequest.builder()
                .originalUrl("https://example.com/auto")
                .build();

        MvcResult result = mockMvc.perform(post("/api/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(autoReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.shortCode").isNotEmpty())
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        long urlId = data.path("id").asLong();
        String shortCode = data.path("shortCode").asString();

        // Simulate link expiration in DB and run scheduler
        Url entity = urlRepository.findById(urlId).orElseThrow();
        entity.setExpiresAt(Instant.now().minus(5, ChronoUnit.MINUTES));
        urlRepository.saveAndFlush(entity);

        int deactivated = expirationScheduler.deactivateExpiredLinks();
        assertThat(deactivated).isEqualTo(1);

        mockMvc.perform(get("/" + shortCode))
                .andExpect(status().isGone());
    }

    @Test
    void shouldEnforceAdminTakedownAuthorizationAndDisableAbusiveLink() throws Exception {
        CreateUrlRequest req = CreateUrlRequest.builder()
                .originalUrl("https://example.com/suspicious")
                .customAlias("caseCheck1")
                .build();

        MvcResult created = mockMvc.perform(post("/api/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        long urlId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Case-distinct alias remains allowed
        CreateUrlRequest caseVariant = CreateUrlRequest.builder()
                .originalUrl("https://example.com/other")
                .customAlias("CaseCheck1")
                .build();
        mockMvc.perform(post("/api/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(caseVariant)))
                .andExpect(status().isCreated());

        // Regular user cannot call admin takedown -> 403
        mockMvc.perform(patch("/api/admin/urls/" + urlId + "/takedown")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isForbidden());

        // Admin user can take down link -> 200 and link returns 410
        userRepository.saveAndFlush(User.builder()
                .name("Admin User")
                .email("admin@example.com")
                .password(passwordEncoder.encode("AdminPass123!"))
                .role(Role.ADMIN)
                .build());

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin@example.com", "AdminPass123!"))))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .path("data").path("accessToken").asString();

        mockMvc.perform(patch("/api/admin/urls/" + urlId + "/takedown")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/caseCheck1"))
                .andExpect(status().isGone());
    }

    private String registerAndGetToken(String name, String email) throws Exception {
        RegisterRequest req = RegisterRequest.builder()
                .name(name)
                .email(email)
                .password("Password123!")
                .build();

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("accessToken").asString();
    }
}
