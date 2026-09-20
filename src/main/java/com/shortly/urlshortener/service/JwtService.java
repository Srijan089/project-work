package com.shortly.urlshortener.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Service for generating, parsing, and validating JSON Web Tokens (JWT).
 * <p>
 * Implements the HMAC-SHA256 (HS256) algorithm to cryptographically sign tokens
 * so the server can verify they haven't been tampered with by the client.
 */
@Service
public class JwtService {

    // The secret key used for HMAC-SHA256 signatures. Injected from application.properties / .env
    private final SecretKey secretKey;
    
    // Token validity duration in milliseconds (e.g., 86400000ms = 24 hours)
    private final long jwtExpirationMs;

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expiration-ms:86400000}") long jwtExpirationMs) {
        // Convert the string secret into a cryptographically secure Key object
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes());
        this.jwtExpirationMs = jwtExpirationMs;
    }

    /**
     * Generates a new JWT token for an authenticated user.
     *
     * @param userId the user's database ID (custom claim)
     * @param email  the user's email address (standard "sub" claim)
     * @param role   the user's authorization role (custom claim)
     * @return the serialized JWT token string
     */
    public String generateToken(Long userId, String email, String role) {
        return Jwts.builder()
                .subject(email)                              // Standard "sub" claim
                .claim("userId", userId)                     // Custom claim for DB lookups
                .claim("role", role)                         // Custom claim for authorization
                .issuedAt(new Date())                        // Standard "iat" claim
                .expiration(new Date(System.currentTimeMillis() + jwtExpirationMs)) // Standard "exp" claim
                .signWith(secretKey)                         // Cryptographic signature (tamper-proofing)
                .compact();                                  // Serialize to Base64 string
    }

    /**
     * Parses a JWT token string and extracts its claims (payload).
     * <p>
     * IMPORTANT: This method implicitly validates the token's signature and expiration date.
     * If the token was tampered with, or if it has expired, this will throw a JwtException.
     *
     * @param token the JWT string
     * @return the claims payload
     * @throws JwtException if the token is invalid, tampered with, or expired
     */
    public Claims extractAllClaims(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(secretKey)          // The signature MUST match what this key expects
                .build()
                .parseSignedClaims(token)       // Throws exception if invalid
                .getPayload();                  // Returns the decoded JSON payload
    }

    /**
     * Helper to extract the subject (email) claim.
     */
    public String extractEmail(String token) {
        return extractAllClaims(token).getSubject();
    }

    /**
     * Helper to extract the custom userId claim.
     */
    public Long extractUserId(String token) {
        return extractAllClaims(token).get("userId", Long.class);
    }

    /**
     * Helper to extract the custom role claim.
     */
    public String extractRole(String token) {
        return extractAllClaims(token).get("role", String.class);
    }

    /**
     * Checks if the token has expired based on the "exp" claim.
     */
    public boolean isTokenExpired(String token) {
        try {
            Date expiration = extractAllClaims(token).getExpiration();
            return expiration.before(new Date());
        } catch (JwtException e) {
            // If we can't parse it (e.g. signature invalid), treat it as expired/invalid
            return true;
        }
    }
}
