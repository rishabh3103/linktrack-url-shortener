package com.linktrack.linktrack.exception;

/**
 * Thrown when a client exceeds configured request rate limits.
 */
public class RateLimitExceededException extends RuntimeException {

    public RateLimitExceededException(String message) {
        super(message);
    }
}
