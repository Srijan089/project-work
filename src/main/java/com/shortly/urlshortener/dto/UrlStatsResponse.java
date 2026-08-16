package com.shortly.urlshortener.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Response payload containing aggregate click analytics for a shortened URL.
 */
public class UrlStatsResponse {

    private String shortCode;
    private String longUrl;
    private long totalClicks;
    private Instant createdAt;
    private List<DailyClickStat> clicksByDate = new ArrayList<>();
    private List<ReferrerStat> topReferrers = new ArrayList<>();

    public UrlStatsResponse() {
    }

    public UrlStatsResponse(String shortCode, String longUrl, long totalClicks, Instant createdAt,
                            List<DailyClickStat> clicksByDate, List<ReferrerStat> topReferrers) {
        this.shortCode = shortCode;
        this.longUrl = longUrl;
        this.totalClicks = totalClicks;
        this.createdAt = createdAt;
        this.clicksByDate = clicksByDate != null ? clicksByDate : new ArrayList<>();
        this.topReferrers = topReferrers != null ? topReferrers : new ArrayList<>();
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public String getLongUrl() {
        return longUrl;
    }

    public void setLongUrl(String longUrl) {
        this.longUrl = longUrl;
    }

    public long getTotalClicks() {
        return totalClicks;
    }

    public void setTotalClicks(long totalClicks) {
        this.totalClicks = totalClicks;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public List<DailyClickStat> getClicksByDate() {
        return clicksByDate;
    }

    public void setClicksByDate(List<DailyClickStat> clicksByDate) {
        this.clicksByDate = clicksByDate;
    }

    public List<ReferrerStat> getTopReferrers() {
        return topReferrers;
    }

    public void setTopReferrers(List<ReferrerStat> topReferrers) {
        this.topReferrers = topReferrers;
    }

    /**
     * DTO representing click volume on a specific calendar date.
     */
    public static class DailyClickStat {
        private LocalDate date;
        private long count;

        public DailyClickStat() {
        }

        public DailyClickStat(LocalDate date, long count) {
            this.date = date;
            this.count = count;
        }

        public LocalDate getDate() {
            return date;
        }

        public void setDate(LocalDate date) {
            this.date = date;
        }

        public long getCount() {
            return count;
        }

        public void setCount(long count) {
            this.count = count;
        }
    }

    /**
     * DTO representing click volume from a specific HTTP Referrer domain.
     */
    public static class ReferrerStat {
        private String referrer;
        private long count;

        public ReferrerStat() {
        }

        public ReferrerStat(String referrer, long count) {
            this.referrer = referrer;
            this.count = count;
        }

        public String getReferrer() {
            return referrer;
        }

        public void setReferrer(String referrer) {
            this.referrer = referrer;
        }

        public long getCount() {
            return count;
        }

        public void setCount(long count) {
            this.count = count;
        }
    }
}
