package com.shortly.urlshortener.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Domain entity representing a registered user account.
 * <p>
 * Maps to the {@code users} database table. Stores authentication credentials
 * (email + BCrypt-hashed password) and authorization role (ROLE_USER / ROLE_ADMIN).
 * <p>
 * Real-Life Analogy:
 * Like a hotel guest registration card — it holds the guest's identity (email),
 * their room key fingerprint (password hash — never the actual key), and their
 * access tier (standard guest vs. VIP/admin).
 */
public class User {

    private Long id;
    private String email;
    private String password;   // BCrypt hash — NEVER the raw password
    private String role;       // e.g., "ROLE_USER" or "ROLE_ADMIN"
    private Instant createdAt;

    public User() {
    }

    public User(String email, String password, String role) {
        this.email = email;
        this.password = password;
        this.role = role;
        this.createdAt = Instant.now();
    }

    public User(Long id, String email, String password, String role, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.role = role;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(id, user.id) && Objects.equals(email, user.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email);
    }

    @Override
    public String toString() {
        // NEVER log the password hash — even hashed passwords should stay private in logs
        return "User{" +
                "id=" + id +
                ", email='" + email + '\'' +
                ", role='" + role + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
