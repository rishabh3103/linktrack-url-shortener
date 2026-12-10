package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import com.linktrack.linktrack.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

/**
 * Validates submitted destination URLs and custom aliases to block dangerous schemes,
 * self-redirect loops, and reserved platform routes.
 */
@Component
@RequiredArgsConstructor
public class UrlValidator {

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");
    private static final Set<String> RESERVED_ALIASES = Set.of(
            "api", "auth", "admin", "login", "register", "logout", "dashboard", "links",
            "analytics", "profile", "settings", "privacy", "terms", "health",
            "error", "favicon.ico", "robots.txt", "assets", "static"
    );

    private final AppProperties appProperties;

    public String validateAndNormalizeDestination(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new BadRequestException("Destination URL is required");
        }
        String trimmed = rawUrl.trim();
        if (trimmed.length() > 2048) {
            throw new BadRequestException("Destination URL must not exceed 2048 characters");
        }
        if (containsControlChars(trimmed)) {
            throw new BadRequestException("Destination URL contains invalid characters");
        }

        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException ex) {
            throw new BadRequestException("Destination URL is malformed");
        }

        String scheme = uri.getScheme();
        if (scheme == null || !ALLOWED_SCHEMES.contains(scheme.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Only http and https URLs are supported");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new BadRequestException("Destination URL must include a valid host");
        }
        if (uri.getUserInfo() != null) {
            throw new BadRequestException("Destination URL must not contain embedded user credentials");
        }
        if (pointsToSelfDomain(uri)) {
            throw new BadRequestException("Destination URL cannot point to the LinkTrack domain itself");
        }
        return trimmed;
    }

    public boolean isSafeRedirectTarget(String url) {
        try {
            validateAndNormalizeDestination(url);
            return true;
        } catch (BadRequestException ex) {
            return false;
        }
    }

    public String validateCustomAlias(String rawAlias) {
        if (rawAlias == null || rawAlias.isBlank()) {
            return null;
        }
        String alias = rawAlias.trim();
        if (!alias.matches("^[a-zA-Z0-9_-]{3,64}$")) {
            throw new BadRequestException(
                    "Custom alias must be 3-64 characters using only letters, numbers, hyphens, and underscores"
            );
        }
        if (RESERVED_ALIASES.contains(alias.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("This custom alias is reserved and cannot be used");
        }
        return alias;
    }

    private boolean pointsToSelfDomain(URI targetUri) {
        String baseUrl = appProperties.getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            return false;
        }
        try {
            URI baseUri = new URI(baseUrl.trim());
            if (baseUri.getHost() == null || targetUri.getHost() == null) {
                return false;
            }
            boolean sameHost = baseUri.getHost().equalsIgnoreCase(targetUri.getHost());
            int basePort = effectivePort(baseUri);
            int targetPort = effectivePort(targetUri);
            return sameHost && basePort == targetPort;
        } catch (URISyntaxException ex) {
            return false;
        }
    }

    private int effectivePort(URI uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    private boolean containsControlChars(String value) {
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (Character.isISOControl(ch) || Character.isWhitespace(ch)) {
                return true;
            }
        }
        return false;
    }
}
