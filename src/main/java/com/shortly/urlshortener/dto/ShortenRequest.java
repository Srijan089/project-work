package com.shortly.urlshortener.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload for URL shortening endpoint (POST /api/shorten).
 */
public class ShortenRequest {

    @NotBlank(message = "URL cannot be blank")
    @Size(max = 2048, message = "URL exceeds maximum permitted length of 2048 characters")
    @Pattern(
        regexp = "^(https?://).+",
        message = "URL must start with http:// or https://"
    )
    private String longUrl;

    public ShortenRequest() {
    }

    public ShortenRequest(String longUrl) {
        this.longUrl = longUrl;
    }

    public String getLongUrl() {
        return longUrl;
    }

    public void setLongUrl(String longUrl) {
        this.longUrl = longUrl;
    }
}
