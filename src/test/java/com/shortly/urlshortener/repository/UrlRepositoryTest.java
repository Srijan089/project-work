package com.shortly.urlshortener.repository;

import com.shortly.urlshortener.model.Url;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class UrlRepositoryTest {

    private UrlRepository urlRepository;

    @BeforeEach
    void setUp() {
        SingleConnectionDataSource dataSource = new SingleConnectionDataSource();
        dataSource.setDriverClassName("org.h2.Driver");
        dataSource.setUrl("jdbc:h2:mem:urlshortener_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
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

        urlRepository = new UrlRepository(jdbcTemplate);
    }

    @Test
    void save_ShouldPersistUrlAndGenerateId() {
        Url url = new Url("https://example.com", "abc123");
        Url savedUrl = urlRepository.save(url);

        assertThat(savedUrl.getId()).isNotNull();
        assertThat(savedUrl.getShortCode()).isEqualTo("abc123");
        assertThat(savedUrl.getLongUrl()).isEqualTo("https://example.com");
    }

    @Test
    void findByShortCode_ShouldReturnUrl_WhenExists() {
        Url url = new Url("https://google.com", "goog01");
        urlRepository.save(url);

        Optional<Url> found = urlRepository.findByShortCode("goog01");

        assertThat(found).isPresent();
        assertThat(found.get().getLongUrl()).isEqualTo("https://google.com");
    }

    @Test
    void findByShortCode_ShouldReturnEmpty_WhenNotExists() {
        Optional<Url> found = urlRepository.findByShortCode("nonexistent");
        assertThat(found).isEmpty();
    }

    @Test
    void existsByShortCode_ShouldReturnTrue_WhenExists() {
        Url url = new Url("https://github.com", "git01");
        urlRepository.save(url);

        assertThat(urlRepository.existsByShortCode("git01")).isTrue();
        assertThat(urlRepository.existsByShortCode("other")).isFalse();
    }

    @Test
    void updateShortCode_ShouldUpdateShortCode() {
        Url url = new Url("https://stackoverflow.com", "tempCode");
        Url saved = urlRepository.save(url);

        int updated = urlRepository.updateShortCode(saved.getId(), "so123");
        assertThat(updated).isEqualTo(1);

        Optional<Url> found = urlRepository.findByShortCode("so123");
        assertThat(found).isPresent();
    }

    @Test
    void deleteByShortCode_ShouldRemoveUrl() {
        Url url = new Url("https://delete.com", "del01");
        urlRepository.save(url);

        boolean deleted = urlRepository.deleteByShortCode("del01");
        assertThat(deleted).isTrue();
        assertThat(urlRepository.findByShortCode("del01")).isEmpty();
    }
}
