package com.shortly.urlshortener.dto;

/**
 * Response payload returned after successful registration or login.
 * <p>
 * Contains the JWT token that the client must include in the
 * {@code Authorization: Bearer <token>} header for all subsequent API requests.
 * Also includes the user's email and role for frontend display purposes.
 */
public class AuthResponse {

    private String token;
    private String email;
    private String role;

    public AuthResponse() {
    }

    public AuthResponse(String token, String email, String role) {
        this.token = token;
        this.email = email;
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
