package com.shortly.urlshortener.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortly.urlshortener.dto.ShortenRequest;
import com.shortly.urlshortener.dto.ShortenResponse;
import com.shortly.urlshortener.dto.UrlStatsResponse;
import com.shortly.urlshortener.exception.UrlExpiredException;
import com.shortly.urlshortener.exception.UrlNotFoundException;
import com.shortly.urlshortener.security.JwtAuthenticationEntryPoint;
import com.shortly.urlshortener.security.SecurityConfig;
import com.shortly.urlshortener.service.JwtService;
import com.shortly.urlshortener.service.UrlShortenerService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UrlShortenerController.class)
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class})
class UrlShortenerControllerTest {

    private static final String TEST_TOKEN = "test-jwt-token";
    private static final Long TEST_USER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UrlShortenerService urlShortenerService;

    @MockBean
    private JwtService jwtService;

    private void mockAuthenticatedUser() {
        given(jwtService.extractEmail(TEST_TOKEN)).willReturn("user@example.com");
        given(jwtService.extractUserId(TEST_TOKEN)).willReturn(TEST_USER_ID);
        given(jwtService.extractRole(TEST_TOKEN)).willReturn("ROLE_USER");
    }

    @Test
    @DisplayName("POST /api/shorten - should return 201 Created and short URL response payload")
    void shortenUrl_validRequest_returns201Created() throws Exception {
        mockAuthenticatedUser();
        ShortenRequest request = new ShortenRequest("https://www.google.com");
        ShortenResponse response = new ShortenResponse("aB3dE1", "http://localhost:8080/aB3dE1", "https://www.google.com", Instant.now());

        given(urlShortenerService.shortenUrl(any(ShortenRequest.class), eq(TEST_USER_ID))).willReturn(response);

        mockMvc.perform(post("/api/shorten")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortCode").value("aB3dE1"))
                .andExpect(jsonPath("$.shortUrl").value("http://localhost:8080/aB3dE1"))
                .andExpect(jsonPath("$.longUrl").value("https://www.google.com"));
    }

    @Test
    @DisplayName("POST /api/shorten - should return 400 Bad Request when long URL fails DTO validation")
    void shortenUrl_invalidUrlPattern_returns400BadRequest() throws Exception {
        mockAuthenticatedUser();
        ShortenRequest request = new ShortenRequest("ftp://invalid-scheme.com");

        mockMvc.perform(post("/api/shorten")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("GET /{shortCode} - should return 302 Found redirect and pass client metadata to service")
    void redirectToLongUrl_existingCode_returns302AndRedirects() throws Exception {
        String shortCode = "aB3dE1";
        String longUrl = "https://www.google.com";
        String referrer = "https://twitter.com";
        String userAgent = "Mozilla/5.0";

        given(urlShortenerService.getAndRecordClick(eq(shortCode), eq(referrer), eq(userAgent), any()))
                .willReturn(longUrl);

        mockMvc.perform(get("/" + shortCode)
                        .header("Referer", referrer)
                        .header(HttpHeaders.USER_AGENT, userAgent))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, longUrl));

        verify(urlShortenerService).getAndRecordClick(eq(shortCode), eq(referrer), eq(userAgent), any());
    }

    @Test
    @DisplayName("GET /{shortCode} - should return 404 Not Found when short code does not exist")
    void redirectToLongUrl_nonExistingCode_returns404NotFound() throws Exception {
        String shortCode = "unknown";
        given(urlShortenerService.getAndRecordClick(eq(shortCode), any(), any(), any()))
                .willThrow(new UrlNotFoundException(shortCode));

        mockMvc.perform(get("/" + shortCode))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("GET /{shortCode} - should return 410 Gone when short link has expired")
    void redirectToLongUrl_expiredCode_returns410Gone() throws Exception {
        String shortCode = "expiredCode";
        given(urlShortenerService.getAndRecordClick(eq(shortCode), any(), any(), any()))
                .willThrow(new UrlExpiredException(shortCode));

        mockMvc.perform(get("/" + shortCode))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.status").value(410));
    }

    @Test
    @DisplayName("GET /api/stats/{shortCode} - should return 200 OK with analytics stats response")
    void getStats_existingCode_returns200OkWithAnalytics() throws Exception {
        mockAuthenticatedUser();
        String shortCode = "aB3dE1";
        UrlStatsResponse statsResponse = new UrlStatsResponse(
                shortCode,
                "https://www.google.com",
                42L,
                Instant.now(),
                List.of(new UrlStatsResponse.DailyClickStat(LocalDate.parse("2026-08-17"), 42L)),
                List.of(new UrlStatsResponse.ReferrerStat("https://twitter.com", 30L))
        );

        given(urlShortenerService.getStats(shortCode, TEST_USER_ID)).willReturn(statsResponse);

        mockMvc.perform(get("/api/stats/" + shortCode)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortCode").value(shortCode))
                .andExpect(jsonPath("$.totalClicks").value(42))
                .andExpect(jsonPath("$.clicksByDate[0].count").value(42))
                .andExpect(jsonPath("$.topReferrers[0].referrer").value("https://twitter.com"));
    }
}
