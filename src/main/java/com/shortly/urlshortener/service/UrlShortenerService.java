package com.shortly.urlshortener.service;

import com.shortly.urlshortener.dto.ShortenRequest;
import com.shortly.urlshortener.dto.ShortenResponse;
import com.shortly.urlshortener.dto.UrlStatsResponse;
import com.shortly.urlshortener.exception.InvalidUrlException;
import com.shortly.urlshortener.exception.UrlExpiredException;
import com.shortly.urlshortener.exception.UrlNotFoundException;
import com.shortly.urlshortener.exception.ResourceAccessDeniedException;
import com.shortly.urlshortener.model.Click;
import com.shortly.urlshortener.model.Url;
import com.shortly.urlshortener.repository.ClickRepository;
import com.shortly.urlshortener.repository.UrlRepository;
import com.shortly.urlshortener.util.Base62;
import com.shortly.urlshortener.util.UrlValidatorUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Service implementation containing core business logic for the Shortly URL shortener.
 * <p>
 * Handles URL validation, Base62 code generation from database sequence IDs,
 * click metadata logging, and analytics aggregation.
 */
@Service
public class UrlShortenerService {

    private static final Logger log = LoggerFactory.getLogger(UrlShortenerService.class);

    private final UrlRepository urlRepository;
    private final ClickRepository clickRepository;
    private final String baseUrl;

    public UrlShortenerService(UrlRepository urlRepository,
                               ClickRepository clickRepository,
                               @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.urlRepository = urlRepository;
        this.clickRepository = clickRepository;
        this.baseUrl = baseUrl != null ? baseUrl.replaceAll("/+$", "") : "http://localhost:8080";
    }

    /**
     * Shortens a destination URL, generating a unique Base62 short code.
     * Links are now bound to the authenticated user.
     *
     * @param request payload containing destination long URL
     * @param userId ID of the authenticated user creating the link
     * @return response payload containing short code, short URL, and creation timestamp
     * @throws InvalidUrlException if long URL is malformed or points to a restricted host
     */
    public ShortenResponse shortenUrl(ShortenRequest request, Long userId) {
        if (request == null || request.getLongUrl() == null) {
            throw new InvalidUrlException("URL cannot be null or empty");
        }

        String sanitizedUrl = UrlValidatorUtil.sanitize(request.getLongUrl());

        if (!UrlValidatorUtil.isValidUrl(sanitizedUrl)) {
            throw new InvalidUrlException("Invalid URL format: " + sanitizedUrl);
        }

        if (UrlValidatorUtil.isRestrictedHost(sanitizedUrl)) {
            throw new InvalidUrlException("URL points to a restricted internal host or loopback address");
        }

        Url url = new Url();
        url.setLongUrl(sanitizedUrl);
        url.setCreatedAt(Instant.now());
        url.setUserId(userId); // Bind link to the user

        // 1. Initial save to generate primary key ID
        Url savedUrl = urlRepository.save(url);

        // 2. Generate Base62 short code from the unique database ID
        String shortCode = Base62.encode(savedUrl.getId());
        savedUrl.setShortCode(shortCode);

        // 3. Persist generated short code back to database
        urlRepository.updateShortCode(savedUrl.getId(), shortCode);

        log.info("Successfully shortened URL [ID: {}] to short code [{}]", savedUrl.getId(), shortCode);

        String shortUrl = buildShortUrl(shortCode);
        return new ShortenResponse(shortCode, shortUrl, sanitizedUrl, savedUrl.getCreatedAt());
    }

    /**
     * Resolves a short code to its destination long URL and records click analytics metadata.
     *
     * @param shortCode target short code
     * @param referrer  HTTP referrer header (optional)
     * @param userAgent HTTP user-agent header (optional)
     * @param ipAddress client IP address (optional)
     * @return target destination long URL
     * @throws UrlNotFoundException if short code does not exist
     * @throws UrlExpiredException  if link has expired
     */
    public String getAndRecordClick(String shortCode, String referrer, String userAgent, String ipAddress) {
        Url url = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException(shortCode));

        if (url.isExpired()) {
            log.warn("Attempted access to expired short URL code [{}]", shortCode);
            throw new UrlExpiredException(shortCode);
        }

        // Record click event
        Click click = new Click();
        click.setUrlId(url.getId());
        click.setClickedAt(Instant.now());
        click.setReferrer(referrer);
        click.setUserAgent(userAgent);
        click.setIpAddress(ipAddress);

        clickRepository.save(click);

        log.debug("Recorded click for short code [{}] from IP [{}]", shortCode, ipAddress);

        return url.getLongUrl();
    }

    /**
     * Retrieves aggregated click analytics for a given short code.
     * VERIFIES OWNERSHIP: Only the user who created the link can view its stats.
     *
     * @param shortCode target short code
     * @param userId ID of the authenticated user requesting stats
     * @return analytics response payload
     * @throws UrlNotFoundException if short code does not exist
     * @throws ResourceAccessDeniedException if the link belongs to a different user
     */
    public UrlStatsResponse getStats(String shortCode, Long userId) {
        // First check if the URL exists at all
        Url url = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException(shortCode));

        // Then verify ownership
        if (url.getUserId() == null || !url.getUserId().equals(userId)) {
            log.warn("User {} attempted to access stats for shortCode {} owned by user {}", 
                     userId, shortCode, url.getUserId());
            throw new ResourceAccessDeniedException("Analytics for this URL", shortCode);
        }

        long totalClicks = clickRepository.countByUrlId(url.getId());
        List<UrlStatsResponse.DailyClickStat> clicksByDate = clickRepository.getClicksByDate(url.getId());
        List<UrlStatsResponse.ReferrerStat> topReferrers = clickRepository.getTopReferrers(url.getId(), 5);

        return new UrlStatsResponse(
                url.getShortCode(),
                url.getLongUrl(),
                totalClicks,
                url.getCreatedAt(),
                clicksByDate,
                topReferrers
        );
    }

    private String buildShortUrl(String shortCode) {
        return baseUrl + "/" + shortCode;
    }
}
