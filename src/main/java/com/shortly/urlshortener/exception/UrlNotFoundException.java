package com.shortly.urlshortener.exception;

/**
 * Exception thrown when a requested short URL code does not exist in the database.
 * Maps to HTTP 404 (Not Found).
 */
public class UrlNotFoundException extends RuntimeException {

    public UrlNotFoundException(String shortCode) {
        super("Short URL not found for code: " + shortCode);
    }
}
