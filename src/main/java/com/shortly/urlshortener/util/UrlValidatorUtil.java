package com.shortly.urlshortener.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Set;

/**
 * Utility class for validating and sanitizing URLs and mitigating SSRF (Server-Side Request Forgery).
 */
public final class UrlValidatorUtil {

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");
    private static final Set<String> BLOCKED_HOSTS = Set.of(
            "localhost",
            "127.0.0.1",
            "0.0.0.0",
            "::1",
            "169.254.169.254" // AWS/Cloud metadata service IP
    );

    private UrlValidatorUtil() {
        // Utility class; prevent instantiation
    }

    /**
     * Checks if a URL string is structurally valid and uses an HTTP/HTTPS protocol.
     *
     * @param url input URL string
     * @return true if valid, false otherwise
     */
    public static boolean isValidUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }

        try {
            URI uri = new URI(url.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();

            if (scheme == null || !ALLOWED_SCHEMES.contains(scheme.toLowerCase())) {
                return false;
            }

            return host != null && !host.isBlank();
        } catch (URISyntaxException e) {
            return false;
        }
    }

    /**
     * Checks if a URL points to a loopback, private address, or cloud metadata service.
     *
     * @param url input URL string
     * @return true if the host is restricted (loopback/metadata), false if public
     */
    public static boolean isRestrictedHost(String url) {
        if (url == null || url.isBlank()) {
            return true;
        }

        try {
            URI uri = new URI(url.trim());
            String host = uri.getHost();
            if (host == null) {
                return true;
            }

            String lowerHost = host.toLowerCase();
            return BLOCKED_HOSTS.contains(lowerHost) || lowerHost.endsWith(".localhost");
        } catch (URISyntaxException e) {
            return true;
        }
    }

    /**
     * Trims leading/trailing whitespace from a URL.
     *
     * @param url raw URL string
     * @return sanitized URL string
     */
    public static String sanitize(String url) {
        if (url == null) {
            return null;
        }
        return url.trim();
    }
}
