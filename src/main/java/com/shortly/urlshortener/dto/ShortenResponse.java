package com.shortly.urlshortener.dto;

import java.time.Instant;

/**
 * Response payload returned after successfully shortening a URL.
 */
public class ShortenResponse {

    private String shortCode;
    private String shortUrl;
    private String longUrl;
    private Instant createdAt;

    public ShortenResponse() {
    }

    public ShortenResponse(String shortCode, String shortUrl, String longUrl, Instant createdAt) {
        this.shortCode = shortCode;
        this.shortUrl = shortUrl;
        this.longUrl = longUrl;
        this.createdAt = createdAt;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public String getShortUrl() {
        return shortUrl;
    }

    public void setShortUrl(String shortUrl) {
        this.shortUrl = shortUrl;
    }

    public String getLongUrl() {
        return longUrl;
    }

    public void setLongUrl(String longUrl) {
        this.longUrl = longUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
