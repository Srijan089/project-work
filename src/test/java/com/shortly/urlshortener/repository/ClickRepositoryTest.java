package com.shortly.urlshortener.repository;

import com.shortly.urlshortener.dto.UrlStatsResponse;
import com.shortly.urlshortener.model.Click;
import com.shortly.urlshortener.model.Url;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ClickRepositoryTest {

    private ClickRepository clickRepository;
    private UrlRepository urlRepository;

    @BeforeEach
    void setUp() {
        SingleConnectionDataSource dataSource = new SingleConnectionDataSource();
        dataSource.setDriverClassName("org.h2.Driver");
        dataSource.setUrl("jdbc:h2:mem:clickrepository_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
        dataSource.setUsername("sa");
        dataSource.setPassword("");

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

        jdbcTemplate.execute("DROP TABLE IF EXISTS clicks;");
        jdbcTemplate.execute("DROP TABLE IF EXISTS urls;");

        jdbcTemplate.execute("""
            CREATE TABLE urls (
                id BIGSERIAL PRIMARY KEY,
                long_url TEXT NOT NULL,
                short_code VARCHAR(10) NOT NULL UNIQUE,
                created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
                expires_at TIMESTAMP WITH TIME ZONE,
                user_id BIGINT
            );
        """);

        jdbcTemplate.execute("""
            CREATE TABLE clicks (
                id BIGSERIAL PRIMARY KEY,
                url_id BIGINT NOT NULL REFERENCES urls(id) ON DELETE CASCADE,
                clicked_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
                referrer VARCHAR(255),
                user_agent TEXT,
                ip_address VARCHAR(45)
            );
        """);

        urlRepository = new UrlRepository(jdbcTemplate);
        clickRepository = new ClickRepository(jdbcTemplate);
    }

    @Test
    void save_ShouldPersistClickAndGenerateId() {
        Url savedUrl = urlRepository.save(new Url("https://target.com", "targ01"));

        Click click = new Click(savedUrl.getId(), "https://twitter.com", "Mozilla/5.0", "127.0.0.1");
        Click savedClick = clickRepository.save(click);

        assertThat(savedClick.getId()).isNotNull();
        assertThat(savedClick.getUrlId()).isEqualTo(savedUrl.getId());
        assertThat(savedClick.getReferrer()).isEqualTo("https://twitter.com");
    }

    @Test
    void countByUrlId_ShouldReturnCorrectCount() {
        Url savedUrl = urlRepository.save(new Url("https://target.com", "targ02"));

        clickRepository.save(new Click(savedUrl.getId(), "https://t.co", "Chrome", "1.1.1.1"));
        clickRepository.save(new Click(savedUrl.getId(), "https://t.co", "Safari", "2.2.2.2"));

        long count = clickRepository.countByUrlId(savedUrl.getId());
        assertThat(count).isEqualTo(2L);
    }

    @Test
    void getClicksByDate_ShouldAggregateDailyClicks() {
        Url savedUrl = urlRepository.save(new Url("https://target.com", "targ03"));

        clickRepository.save(new Click(savedUrl.getId(), "https://twitter.com", "Chrome", "1.1.1.1"));
        clickRepository.save(new Click(savedUrl.getId(), "https://linkedin.com", "Firefox", "2.2.2.2"));

        List<UrlStatsResponse.DailyClickStat> dailyStats = clickRepository.getClicksByDate(savedUrl.getId());

        assertThat(dailyStats).isNotEmpty();
        assertThat(dailyStats.get(0).getCount()).isEqualTo(2L);
    }

    @Test
    void getTopReferrers_ShouldAggregateReferrersAndHandleEmptyAsDirect() {
        Url savedUrl = urlRepository.save(new Url("https://target.com", "targ04"));

        // 3 clicks from Twitter
        clickRepository.save(new Click(savedUrl.getId(), "https://twitter.com", "Chrome", "1.1.1.1"));
        clickRepository.save(new Click(savedUrl.getId(), "https://twitter.com", "Firefox", "2.2.2.2"));
        clickRepository.save(new Click(savedUrl.getId(), "https://twitter.com", "Edge", "5.5.5.5"));

        // 2 direct clicks (empty / null)
        clickRepository.save(new Click(savedUrl.getId(), "", "Safari", "3.3.3.3"));
        clickRepository.save(new Click(savedUrl.getId(), null, "Edge", "4.4.4.4"));

        List<UrlStatsResponse.ReferrerStat> topReferrers = clickRepository.getTopReferrers(savedUrl.getId(), 5);

        assertThat(topReferrers).hasSize(2);
        assertThat(topReferrers.get(0).getReferrer()).isEqualTo("https://twitter.com");
        assertThat(topReferrers.get(0).getCount()).isEqualTo(3L);

        assertThat(topReferrers.get(1).getReferrer()).isEqualTo("Direct / None");
        assertThat(topReferrers.get(1).getCount()).isEqualTo(2L);
    }
}
