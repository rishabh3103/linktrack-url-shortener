package com.linktrack.linktrack.exception;

/**
 * Thrown when a short URL cannot redirect because it was deleted, disabled, or expired.
 */
public class LinkUnavailableException extends RuntimeException {

    public LinkUnavailableException(String message) {
        super(message);
    }
}
