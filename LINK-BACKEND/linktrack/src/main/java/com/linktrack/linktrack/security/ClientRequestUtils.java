package com.linktrack.linktrack.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Extracts sanitized client metadata from HTTP requests.
 */
public final class ClientRequestUtils {

    private ClientRequestUtils() {
    }

    /**
     * Resolves the visitor IP address using the first entry in X-Forwarded-For when present,
     * falling back to {@link HttpServletRequest#getRemoteAddr()}.
     */
    public static String extractClientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            String first = forwardedFor.split(",")[0].trim();
            if (!first.isEmpty()) {
                return first;
            }
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        String remoteAddr = request.getRemoteAddr();
        return remoteAddr != null && !remoteAddr.isBlank() ? remoteAddr : "unknown";
    }
}
