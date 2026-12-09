package com.linktrack.linktrack.exception;

/**
 * Thrown when a client request fails domain-level validation or business preconditions.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
