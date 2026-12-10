package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;

/**
 * Extracts privacy-safe analytics metadata without persisting raw IP addresses or trusting unverified headers.
 */
@Component
@RequiredArgsConstructor
public class ClickMetadataExtractor {

    private static final int MIN_SALT_LENGTH = 16;
    private static final Set<String> ISO_COUNTRIES = Set.of(Locale.getISOCountries());

    private final AppProperties appProperties;
    private String validatedSalt;

    @PostConstruct
    void init() {
        String salt = appProperties.getSecurity().getIpHashSalt();
        if (salt == null || salt.isBlank() || salt.trim().length() < MIN_SALT_LENGTH) {
            throw new IllegalStateException(
                    "IP_HASH_SALT must be configured with at least " + MIN_SALT_LENGTH + " characters"
            );
        }
        this.validatedSalt = salt.trim();
    }

    /**
     * Produces a salted SHA-256 hash of the visitor IP address for approximate unique visitor counting.
     */
    public String anonymizeIp(String clientIp) {
        if (clientIp == null || clientIp.isBlank() || "unknown".equalsIgnoreCase(clientIp)) {
            return null;
        }
        String input = validatedSalt + ":" + clientIp.trim();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

    /**
     * Normalizes an HTTP Referer header down to its hostname, returning null for direct visits.
     */
    public String extractReferrerHost(String refererHeader) {
        if (refererHeader == null || refererHeader.isBlank()) {
            return null;
        }
        String trimmed = refererHeader.trim();
        try {
            URI uri = new URI(trimmed);
            String host = uri.getHost();
            if (host != null && !host.isBlank()) {
                String cleanHost = host.toLowerCase(Locale.ROOT);
                if (cleanHost.startsWith("www.")) {
                    cleanHost = cleanHost.substring(4);
                }
                return truncate(cleanHost, 512);
            }
        } catch (URISyntaxException ignored) {
            // Fall through when referer is non-standard.
        }
        return null;
    }

    /**
     * Reads a 2-letter ISO 3166-1 country code only when proxy geolocation header trust is explicitly enabled.
     */
    public String extractTrustedCountry(String countryHeader) {
        if (!appProperties.getSecurity().isTrustProxyGeoHeaders()) {
            return null;
        }
        if (countryHeader == null || countryHeader.isBlank()) {
            return null;
        }
        String cleaned = countryHeader.trim().toUpperCase(Locale.ROOT);
        if (!ISO_COUNTRIES.contains(cleaned)) {
            return null;
        }
        return cleaned;
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
