package com.shortly.urlshortener.security;

import com.shortly.urlshortener.service.JwtService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * The core interceptor for JWT authentication.
 * <p>
 * This filter runs once per HTTP request BEFORE the request reaches the controller.
 * Its job is to:
 * 1. Look for the "Authorization: Bearer <token>" header
 * 2. Validate the token's cryptographic signature and expiration via JwtService
 * 3. Extract the user's identity (email, userId, role) from the payload
 * 4. Populate Spring's SecurityContextHolder so the Controller knows who is logged in
 * <p>
 * If the token is missing or invalid, the filter simply passes the request along
 * as "anonymous". The SecurityConfig then decides if the endpoint requires login.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // 1. Extract the Authorization header
        String authHeader = request.getHeader("Authorization");

        // 2. Check if it exists and follows the Bearer scheme
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            // Not a JWT request. Pass it to the next filter (request remains anonymous).
            filterChain.doFilter(request, response);
            return;
        }

        // 3. Extract the actual token string
        String token = authHeader.substring(7);

        try {
            // 4. Validate token and extract claims
            // (extractEmail implicitly validates the signature and expiration)
            String email = jwtService.extractEmail(token);
            Long userId = jwtService.extractUserId(token);
            String role = jwtService.extractRole(token);

            // 5. If valid and not already authenticated in this thread
            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {

                // Create a Spring Security Authentication object
                // We use SimpleGrantedAuthority to map our custom "ROLE_USER" to Spring's role system
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        email,
                        null, // No credentials (password) needed, the JWT proved identity
                        Collections.singletonList(new SimpleGrantedAuthority(role))
                );

                // Store our custom userId in the details object so controllers can access it easily
                authToken.setDetails(userId);

                // 6. Set the authenticated user in the global SecurityContext
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        } catch (JwtException e) {
            // Token is invalid, tampered with, or expired.
            // We do NOT throw an exception here. We simply don't set the SecurityContext.
            // This leaves the request as "anonymous", and SecurityConfig will return a 401
            // if the endpoint requires authentication.
            logger.warn("Invalid JWT token: " + e.getMessage());
        }

        // 7. Continue the request down the filter chain
        filterChain.doFilter(request, response);
    }
}
