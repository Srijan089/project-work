package com.shortly.urlshortener.service;

import com.shortly.urlshortener.dto.ShortenRequest;
import com.shortly.urlshortener.dto.ShortenResponse;
import com.shortly.urlshortener.dto.UrlStatsResponse;
import com.shortly.urlshortener.exception.InvalidUrlException;
import com.shortly.urlshortener.exception.ResourceAccessDeniedException;
import com.shortly.urlshortener.exception.UrlExpiredException;
import com.shortly.urlshortener.exception.UrlNotFoundException;
import com.shortly.urlshortener.model.Click;
import com.shortly.urlshortener.model.Url;
import com.shortly.urlshortener.repository.ClickRepository;
import com.shortly.urlshortener.repository.UrlRepository;
import com.shortly.urlshortener.util.Base62;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UrlShortenerServiceTest {

    @Mock
    private UrlRepository urlRepository;

    @Mock
    private ClickRepository clickRepository;

    private UrlShortenerService urlShortenerService;

    private static final String BASE_URL = "http://localhost:8080";
    private static final Long TEST_USER_ID = 1L;

    @BeforeEach
    void setUp() {
        urlShortenerService = new UrlShortenerService(urlRepository, clickRepository, BASE_URL);
    }

    @Test
    @DisplayName("shortenUrl() should generate Base62 short code and return ShortenResponse for valid long URL")
    void shortenUrl_Success() {
        String longUrl = "https://example.com/some/long/path";
        ShortenRequest request = new ShortenRequest(longUrl);

        Url mockSavedUrl = new Url();
        mockSavedUrl.setId(125L);
        mockSavedUrl.setLongUrl(longUrl);
        mockSavedUrl.setCreatedAt(Instant.now());

        when(urlRepository.save(any(Url.class))).thenReturn(mockSavedUrl);
        when(urlRepository.updateShortCode(eq(125L), anyString())).thenReturn(1);

        ShortenResponse response = urlShortenerService.shortenUrl(request, TEST_USER_ID);

        String expectedShortCode = Base62.encode(125L);
        assertThat(response).isNotNull();
        assertThat(response.getShortCode()).isEqualTo(expectedShortCode);
        assertThat(response.getShortUrl()).isEqualTo(BASE_URL + "/" + expectedShortCode);
        assertThat(response.getLongUrl()).isEqualTo(longUrl);
        assertThat(response.getCreatedAt()).isNotNull();

        verify(urlRepository).save(any(Url.class));
        verify(urlRepository).updateShortCode(125L, expectedShortCode);
    }

    @Test
    @DisplayName("shortenUrl() should throw InvalidUrlException when input request or longUrl is null")
    void shortenUrl_NullInput_ThrowsInvalidUrlException() {
        assertThatThrownBy(() -> urlShortenerService.shortenUrl(null, TEST_USER_ID))
                .isInstanceOf(InvalidUrlException.class)
                .hasMessageContaining("URL cannot be null or empty");

        assertThatThrownBy(() -> urlShortenerService.shortenUrl(new ShortenRequest(null), TEST_USER_ID))
                .isInstanceOf(InvalidUrlException.class)
                .hasMessageContaining("URL cannot be null or empty");
    }

    @Test
    @DisplayName("shortenUrl() should throw InvalidUrlException for malformed URLs")
    void shortenUrl_MalformedUrl_ThrowsInvalidUrlException() {
        ShortenRequest request = new ShortenRequest("ftp://invalid-protocol.com");

        assertThatThrownBy(() -> urlShortenerService.shortenUrl(request, TEST_USER_ID))
                .isInstanceOf(InvalidUrlException.class)
                .hasMessageContaining("Invalid URL format");

        verifyNoInteractions(urlRepository);
    }

    @Test
    @DisplayName("shortenUrl() should throw InvalidUrlException for restricted/SSRF hosts")
    void shortenUrl_RestrictedHost_ThrowsInvalidUrlException() {
        ShortenRequest request = new ShortenRequest("http://localhost:8080/admin");

        assertThatThrownBy(() -> urlShortenerService.shortenUrl(request, TEST_USER_ID))
                .isInstanceOf(InvalidUrlException.class)
                .hasMessageContaining("restricted internal host");

        verifyNoInteractions(urlRepository);
    }

    @Test
    @DisplayName("getAndRecordClick() should return destination URL and persist Click record")
    void getAndRecordClick_Success() {
        String shortCode = "11";
        Long urlId = 63L;
        String longUrl = "https://spring.io/projects/spring-boot";

        Url mockUrl = new Url();
        mockUrl.setId(urlId);
        mockUrl.setShortCode(shortCode);
        mockUrl.setLongUrl(longUrl);
        mockUrl.setCreatedAt(Instant.now());

        when(urlRepository.findByShortCode(shortCode)).thenReturn(Optional.of(mockUrl));

        String resultLongUrl = urlShortenerService.getAndRecordClick(
                shortCode,
                "https://google.com",
                "Mozilla/5.0",
                "192.168.1.1"
        );

        assertThat(resultLongUrl).isEqualTo(longUrl);

        ArgumentCaptor<Click> clickCaptor = ArgumentCaptor.forClass(Click.class);
        verify(clickRepository).save(clickCaptor.capture());

        Click capturedClick = clickCaptor.getValue();
        assertThat(capturedClick.getUrlId()).isEqualTo(urlId);
        assertThat(capturedClick.getReferrer()).isEqualTo("https://google.com");
        assertThat(capturedClick.getUserAgent()).isEqualTo("Mozilla/5.0");
        assertThat(capturedClick.getIpAddress()).isEqualTo("192.168.1.1");
        assertThat(capturedClick.getClickedAt()).isNotNull();
    }

    @Test
    @DisplayName("getAndRecordClick() should throw UrlNotFoundException when shortCode does not exist")
    void getAndRecordClick_NotFound_ThrowsUrlNotFoundException() {
        when(urlRepository.findByShortCode("nonexistent")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> urlShortenerService.getAndRecordClick("nonexistent", null, null, null))
                .isInstanceOf(UrlNotFoundException.class)
                .hasMessageContaining("Short URL not found for code: nonexistent");

        verifyNoInteractions(clickRepository);
    }

    @Test
    @DisplayName("getAndRecordClick() should throw UrlExpiredException when URL has passed expiration time")
    void getAndRecordClick_Expired_ThrowsUrlExpiredException() {
        String shortCode = "exp12";
        Url mockUrl = new Url();
        mockUrl.setId(100L);
        mockUrl.setShortCode(shortCode);
        mockUrl.setLongUrl("https://expired-link.com");
        mockUrl.setExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));

        when(urlRepository.findByShortCode(shortCode)).thenReturn(Optional.of(mockUrl));

        assertThatThrownBy(() -> urlShortenerService.getAndRecordClick(shortCode, null, null, null))
                .isInstanceOf(UrlExpiredException.class)
                .hasMessageContaining("Short URL has expired: exp12");

        verifyNoInteractions(clickRepository);
    }

    @Test
    @DisplayName("getStats() should compile and return complete UrlStatsResponse")
    void getStats_Success() {
        String shortCode = "stats01";
        Long urlId = 99L;
        String longUrl = "https://github.com";
        Instant createdAt = Instant.now().minus(2, ChronoUnit.DAYS);

        Url mockUrl = new Url();
        mockUrl.setId(urlId);
        mockUrl.setShortCode(shortCode);
        mockUrl.setLongUrl(longUrl);
        mockUrl.setCreatedAt(createdAt);
        mockUrl.setUserId(TEST_USER_ID);

        List<UrlStatsResponse.DailyClickStat> dailyStats = List.of(
                new UrlStatsResponse.DailyClickStat(LocalDate.now(), 15L),
                new UrlStatsResponse.DailyClickStat(LocalDate.now().minusDays(1), 10L)
        );

        List<UrlStatsResponse.ReferrerStat> topReferrers = List.of(
                new UrlStatsResponse.ReferrerStat("https://twitter.com", 18L),
                new UrlStatsResponse.ReferrerStat("Direct / None", 7L)
        );

        when(urlRepository.findByShortCode(shortCode)).thenReturn(Optional.of(mockUrl));
        when(clickRepository.countByUrlId(urlId)).thenReturn(25L);
        when(clickRepository.getClicksByDate(urlId)).thenReturn(dailyStats);
        when(clickRepository.getTopReferrers(urlId, 5)).thenReturn(topReferrers);

        UrlStatsResponse response = urlShortenerService.getStats(shortCode, TEST_USER_ID);

        assertThat(response).isNotNull();
        assertThat(response.getShortCode()).isEqualTo(shortCode);
        assertThat(response.getLongUrl()).isEqualTo(longUrl);
        assertThat(response.getTotalClicks()).isEqualTo(25L);
        assertThat(response.getCreatedAt()).isEqualTo(createdAt);
        assertThat(response.getClicksByDate()).hasSize(2);
        assertThat(response.getTopReferrers()).hasSize(2);
        assertThat(response.getTopReferrers().get(0).getReferrer()).isEqualTo("https://twitter.com");
    }

    @Test
    @DisplayName("getStats() should throw UrlNotFoundException when shortCode does not exist")
    void getStats_NotFound_ThrowsUrlNotFoundException() {
        when(urlRepository.findByShortCode("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> urlShortenerService.getStats("unknown", TEST_USER_ID))
                .isInstanceOf(UrlNotFoundException.class)
                .hasMessageContaining("Short URL not found for code: unknown");

        verifyNoInteractions(clickRepository);
    }

    @Test
    @DisplayName("getStats() should throw ResourceAccessDeniedException when user does not own URL")
    void getStats_NotOwner_ThrowsResourceAccessDeniedException() {
        String shortCode = "other01";
        Url mockUrl = new Url();
        mockUrl.setId(50L);
        mockUrl.setShortCode(shortCode);
        mockUrl.setLongUrl("https://github.com");
        mockUrl.setUserId(999L);

        when(urlRepository.findByShortCode(shortCode)).thenReturn(Optional.of(mockUrl));

        assertThatThrownBy(() -> urlShortenerService.getStats(shortCode, TEST_USER_ID))
                .isInstanceOf(ResourceAccessDeniedException.class);

        verifyNoInteractions(clickRepository);
    }
}
