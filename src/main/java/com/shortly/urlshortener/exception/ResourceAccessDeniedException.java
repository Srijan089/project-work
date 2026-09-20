package com.shortly.urlshortener.exception;

/**
 * Exception thrown when a user attempts to access a resource they do not own.
 * For example, User A trying to view User B's link statistics.
 * Maps to HTTP 403 (Forbidden).
 * <p>
 * Named differently from Spring Security's AccessDeniedException to avoid
 * classpath collision and to keep our exception handling self-contained.
 */
public class ResourceAccessDeniedException extends RuntimeException {

    public ResourceAccessDeniedException(String message) {
        super(message);
    }

    public ResourceAccessDeniedException(String resource, String shortCode) {
        super("You do not have permission to access " + resource + ": " + shortCode);
    }
}
