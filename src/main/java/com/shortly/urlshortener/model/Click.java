package com.shortly.urlshortener.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Domain entity representing an individual click event on a shortened URL.
 */
public class Click {

    private Long id;
    private Long urlId;
    private Instant clickedAt;
    private String referrer;
    private String userAgent;
    private String ipAddress;

    public Click() {
    }

    public Click(Long urlId, String referrer, String userAgent, String ipAddress) {
        this.urlId = urlId;
        this.clickedAt = Instant.now();
        this.referrer = referrer;
        this.userAgent = userAgent;
        this.ipAddress = ipAddress;
    }

    public Click(Long id, Long urlId, Instant clickedAt, String referrer, String userAgent, String ipAddress) {
        this.id = id;
        this.urlId = urlId;
        this.clickedAt = clickedAt;
        this.referrer = referrer;
        this.userAgent = userAgent;
        this.ipAddress = ipAddress;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUrlId() {
        return urlId;
    }

    public void setUrlId(Long urlId) {
        this.urlId = urlId;
    }

    public Instant getClickedAt() {
        return clickedAt;
    }

    public void setClickedAt(Instant clickedAt) {
        this.clickedAt = clickedAt;
    }

    public String getReferrer() {
        return referrer;
    }

    public void setReferrer(String referrer) {
        this.referrer = referrer;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Click click = (Click) o;
        return Objects.equals(id, click.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Click{" +
                "id=" + id +
                ", urlId=" + urlId +
                ", clickedAt=" + clickedAt +
                ", referrer='" + referrer + '\'' +
                ", ipAddress='" + ipAddress + '\'' +
                '}';
    }
}
