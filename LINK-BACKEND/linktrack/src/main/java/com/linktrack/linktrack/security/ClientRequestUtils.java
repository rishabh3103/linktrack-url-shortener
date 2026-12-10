package com.linktrack.linktrack.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Extracts client connection metadata without trusting spoofable client-supplied forwarding headers.
 * When deployed behind a trusted reverse proxy, configure Spring's {@code server.forward-headers-strategy}
 * and trusted proxy list so {@link HttpServletRequest#getRemoteAddr()} reflects the verified client IP.
 */
public final class ClientRequestUtils {

    private ClientRequestUtils() {
    }

    public static String extractClientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        String remoteAddr = request.getRemoteAddr();
        return remoteAddr != null && !remoteAddr.isBlank() ? remoteAddr.trim() : "unknown";
    }
}
