package com.shortly.urlshortener.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * The master configuration for Spring Security.
 * <p>
 * This class defines the "rules of the building":
 * - Which endpoints are public (permit all)
 * - Which endpoints require a token (authenticated)
 * - Where our custom JwtAuthenticationFilter sits in the chain
 * - Disabling sessions (since JWT is stateless)
 * - Wiring up the BCrypt password encoder
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final JwtAuthenticationEntryPoint jwtAuthEntryPoint;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter,
                          JwtAuthenticationEntryPoint jwtAuthEntryPoint) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.jwtAuthEntryPoint = jwtAuthEntryPoint;
    }

    /**
     * Configures the main security filter chain.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // 1. Disable CSRF (Cross-Site Request Forgery)
            // CSRF protection is necessary when using cookie-based sessions.
            // Since we use stateless JWTs sent in the Authorization header, CSRF is disabled.
            .csrf(csrf -> csrf.disable())

            // 2. Set session management to STATELESS
            // Tells Spring not to create or use HTTP sessions (JSESSIONID).
            // Every request must be authenticated independently via the JWT token.
            .sessionManagement(session -> 
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // 3. Handle Unauthorized requests
            // Route unauthorized requests to our custom JSON entry point instead of a default HTML page.
            .exceptionHandling(exception -> 
                exception.authenticationEntryPoint(jwtAuthEntryPoint))

            // 4. Define Endpoint Access Rules
            .authorizeHttpRequests(auth -> auth
                // Public endpoints: Registration and Login
                .requestMatchers("/api/auth/**").permitAll()
                
                // Public endpoint: The actual short link redirect (GET /{shortCode})
                // We use HttpMethod.GET to ensure only GET requests are allowed here
                .requestMatchers(HttpMethod.GET, "/{shortCode:[a-zA-Z0-9]+}").permitAll()
                
                // Protected endpoints: Everything else under /api/ (shorten, stats)
                .requestMatchers("/api/**").authenticated()
                
                // Fallback: Deny anything else by default for security
                .anyRequest().denyAll()
            )

            // 5. Insert our custom JWT filter
            // We place it BEFORE Spring's default UsernamePasswordAuthenticationFilter.
            // This ensures our filter processes the JWT and sets the SecurityContext
            // before Spring tries to authenticate the request itself.
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Configures the global PasswordEncoder bean.
     * <p>
     * We use BCrypt with a cost factor of 12.
     * Cost factor 12 means the hashing algorithm runs 2^12 (4,096) iterations.
     * This makes it intentionally slow (key stretching) to defend against brute-force
     * and rainbow table attacks if the database is ever compromised.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
