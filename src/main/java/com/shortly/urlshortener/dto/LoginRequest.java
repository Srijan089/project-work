package com.shortly.urlshortener.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for user login endpoint (POST /api/auth/login).
 * <p>
 * Lighter validation than {@link RegisterRequest} — we only check for non-blank fields.
 * The actual credential verification (email exists + BCrypt password match) happens
 * in the service layer, not via DTO annotations.
 */
public class LoginRequest {

    @NotBlank(message = "Email is required")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    public LoginRequest() {
    }

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
