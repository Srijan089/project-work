package com.shortly.urlshortener.exception;

/**
 * Exception thrown when a user attempts to register with an email that already exists.
 * Maps to HTTP 409 (Conflict).
 */
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String email) {
        super("An account with this email already exists: " + email);
    }
}
