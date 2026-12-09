package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Extracts privacy-safe analytics metadata without persisting raw IP addresses or fabricating geolocation.
 */
@Component
@RequiredArgsConstructor
public class ClickMetadataExtractor {

    private final AppProperties appProperties;

    /**
     * Produces a salted SHA-256 hash of the visitor IP address for approximate unique visitor counting.
     */
    public String anonymizeIp(String clientIp) {
        if (clientIp == null || clientIp.isBlank() || "unknown".equalsIgnoreCase(clientIp)) {
            return null;
        }
        String salt = appProperties.getSecurity().getIpHashSalt();
        String input = (salt != null ? salt : "") + ":" + clientIp.trim();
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
     * Reads country code only when supplied by a trusted upstream edge proxy header.
     * Returns null when reliable geolocation is unavailable (never fabricates countries).
     */
    public String extractTrustedCountry(String countryHeader) {
        if (countryHeader == null || countryHeader.isBlank()) {
            return null;
        }
        String cleaned = countryHeader.trim().toUpperCase(Locale.ROOT);
        if ("XX".equals(cleaned) || "UNKNOWN".equals(cleaned) || "T1".equals(cleaned)) {
            return null;
        }
        if (cleaned.matches("^[A-Z]{2}$") || cleaned.matches("^[A-Za-z ]{2,60}$")) {
            return truncate(cleaned, 100);
        }
        return null;
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
