package com.linktrack.linktrack.exception;

/**
 * Thrown when attempting to create or update a resource with a conflicting unique identifier.
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
