package com.shortly.urlshortener.exception;

/**
 * Exception thrown when a short URL has expired.
 * Maps to HTTP 410 (Gone).
 */
public class UrlExpiredException extends RuntimeException {

    public UrlExpiredException(String shortCode) {
        super("Short URL has expired: " + shortCode);
    }
}
