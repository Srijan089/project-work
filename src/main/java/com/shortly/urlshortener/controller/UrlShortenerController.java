package com.shortly.urlshortener.controller;

import com.shortly.urlshortener.dto.ShortenRequest;
import com.shortly.urlshortener.dto.ShortenResponse;
import com.shortly.urlshortener.dto.UrlStatsResponse;
import com.shortly.urlshortener.service.UrlShortenerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

/**
 * REST controller exposing API endpoints for URL shortening, 
 * HTTP 302 redirection with click analytics tracking, and URL statistics retrieval.
 */
@RestController
public class UrlShortenerController {

    private static final Logger log = LoggerFactory.getLogger(UrlShortenerController.class);

    private final UrlShortenerService urlShortenerService;

    public UrlShortenerController(UrlShortenerService urlShortenerService) {
        this.urlShortenerService = urlShortenerService;
    }

    /**
     * Shortens a destination URL.
     *
     * @param request JSON payload containing original long URL
     * @return HTTP 201 Created with short code, short URL, and creation timestamp
     */
    @PostMapping("/api/shorten")
    public ResponseEntity<ShortenResponse> shortenUrl(@Valid @RequestBody ShortenRequest request) {
        Long userId = getAuthenticatedUserId();
        log.info("Received request to shorten URL from user [{}]: {}", userId, request.getLongUrl());
        
        ShortenResponse response = urlShortenerService.shortenUrl(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Resolves a short code, records click analytics metadata, and redirects client to destination URL.
     *
     * @param shortCode target short code
     * @param servletRequest HTTP request object used for IP, Referrer, and User-Agent extraction
     * @return HTTP 302 Found redirect to target long URL
     */
    @GetMapping("/{shortCode}")
    public ResponseEntity<Void> redirectToLongUrl(
            @PathVariable String shortCode,
            HttpServletRequest servletRequest) {

        String referrer = extractHeader(servletRequest, "Referer", "Referrer");
        String userAgent = servletRequest.getHeader(HttpHeaders.USER_AGENT);
        String ipAddress = extractClientIp(servletRequest);

        log.debug("Processing redirect for short code [{}] (IP: {}, User-Agent: {})", shortCode, ipAddress, userAgent);

        String destinationUrl = urlShortenerService.getAndRecordClick(shortCode, referrer, userAgent, ipAddress);

        return ResponseEntity
                .status(HttpStatus.FOUND)
                .location(URI.create(destinationUrl))
                .build();
    }

    /**
     * Retrieves aggregated click statistics for a short code.
     *
     * @param shortCode target short code
     * @return HTTP 200 OK with total click count, daily breakdown, and top referrers
     */
    @GetMapping("/api/stats/{shortCode}")
    public ResponseEntity<UrlStatsResponse> getStats(@PathVariable String shortCode) {
        Long userId = getAuthenticatedUserId();
        log.info("Received request for stats of short code [{}] from user [{}]", shortCode, userId);
        
        UrlStatsResponse stats = urlShortenerService.getStats(shortCode, userId);
        return ResponseEntity.ok(stats);
    }

    /**
     * Helper to extract the authenticated user's ID from the SecurityContext.
     * Assumes the request has passed through JwtAuthenticationFilter.
     */
    private Long getAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getDetails() instanceof Long) {
            return (Long) authentication.getDetails();
        }
        return null;
    }

    private String extractHeader(HttpServletRequest request, String... headerNames) {
        for (String headerName : headerNames) {
            String value = request.getHeader(headerName);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String extractClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            // If multiple proxies exist, the first IP is the client IP
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
