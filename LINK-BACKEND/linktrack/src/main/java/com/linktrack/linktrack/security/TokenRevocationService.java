package com.linktrack.linktrack.security;

import java.time.Instant;

/**
 * Tracks revoked JWT token IDs until their natural expiration so explicit logouts invalidate tokens.
 */
public interface TokenRevocationService {

    void revokeToken(String tokenId, Instant expiresAt);

    boolean isTokenRevoked(String tokenId);
}
