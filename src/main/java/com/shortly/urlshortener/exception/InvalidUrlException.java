package com.shortly.urlshortener.exception;

/**
 * Exception thrown when a submitted URL is malformed, invalid, or points to a restricted host.
 * Maps to HTTP 400 (Bad Request).
 */
public class InvalidUrlException extends RuntimeException {

    public InvalidUrlException(String message) {
        super(message);
    }
}
