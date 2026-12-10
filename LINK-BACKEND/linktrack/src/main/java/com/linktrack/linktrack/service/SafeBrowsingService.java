package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import com.linktrack.linktrack.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Optional Google Safe Browsing v4 lookup service to block known phishing and malware URLs
 * when {@code GOOGLE_SAFE_BROWSING_API_KEY} is configured.
 *
 * <p>Note: Google Safe Browsing v4 Lookup API is intended for non-commercial use and deprecated
 * in favor of Safe Browsing v5 / Google Cloud Web Risk API for commercial production deployments.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SafeBrowsingService {

    private static final String ENDPOINT = "https://safebrowsing.googleapis.com/v4/threatMatches:find?key=";

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    public void verifySafeUrl(String destinationUrl) {
        String apiKey = appProperties.getSafeBrowsing().getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            return;
        }

        try {
            Map<String, Object> body = Map.of(
                    "client", Map.of("clientId", "linktrack", "clientVersion", "1.0.0"),
                    "threatInfo", Map.of(
                            "threatTypes", List.of(
                                    "MALWARE",
                                    "SOCIAL_ENGINEERING",
                                    "UNWANTED_SOFTWARE",
                                    "POTENTIALLY_HARMFUL_APPLICATION"
                            ),
                            "platformTypes", List.of("ANY_PLATFORM"),
                            "threatEntryTypes", List.of("URL"),
                            "threatEntries", List.of(Map.of("url", destinationUrl))
                    )
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ENDPOINT + apiKey.trim()))
                    .timeout(Duration.ofMillis(Math.max(500L, appProperties.getSafeBrowsing().getTimeoutMs())))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Safe Browsing API returned non-200 status={}", response.statusCode());
                return;
            }
            if (response.body() != null && !response.body().isBlank()) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode matches = root.path("matches");
                if (matches.isArray() && !matches.isEmpty()) {
                    throw new BadRequestException("Destination URL was flagged as unsafe or malicious");
                }
            }
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Safe Browsing lookup could not complete: {}", ex.getMessage());
        }
    }
}
