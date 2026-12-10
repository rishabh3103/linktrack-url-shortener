package com.linktrack.linktrack.security;

import java.time.Instant;

/**
 * Tracks last activity per JWT session ID to enforce server-side inactivity timeouts.
 */
public interface SessionActivityService {

    void recordSession(String tokenId, long idleTimeoutMs);

    boolean touchIfActive(String tokenId, Instant issuedAt, long idleTimeoutMs);

    void invalidateSession(String tokenId);
}
