package com.linktrack.linktrack.exception;

/**
 * Thrown when an authenticated user attempts an action on a resource they do not own or lack permission for.
 */
public class ForbiddenActionException extends RuntimeException {

    public ForbiddenActionException(String message) {
        super(message);
    }
}
