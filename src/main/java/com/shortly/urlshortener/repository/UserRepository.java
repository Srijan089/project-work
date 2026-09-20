package com.shortly.urlshortener.repository;

import com.shortly.urlshortener.model.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

/**
 * Data access repository for User entities using Spring JDBC.
 * <p>
 * Handles user persistence for authentication (registration & login lookups).
 * Follows the same raw-JDBC pattern as {@link UrlRepository} and {@link ClickRepository}
 * — we write our own SQL for full control and learning.
 */
@Repository
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * RowMapper that converts a database row from the {@code users} table
     * into a {@link User} Java object.
     * <p>
     * Each column maps to a field:
     *   users.id         → User.id
     *   users.email      → User.email
     *   users.password   → User.password (BCrypt hash)
     *   users.role       → User.role
     *   users.created_at → User.createdAt
     */
    private static final RowMapper<User> USER_ROW_MAPPER = (rs, rowNum) -> {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setEmail(rs.getString("email"));
        user.setPassword(rs.getString("password"));
        user.setRole(rs.getString("role"));

        Timestamp createdAtTs = rs.getTimestamp("created_at");
        if (createdAtTs != null) {
            user.setCreatedAt(createdAtTs.toInstant());
        }

        return user;
    };

    /**
     * Saves a new User record into the database.
     * <p>
     * IMPORTANT: The password field MUST already be BCrypt-hashed before calling this method.
     * This repository does NOT handle hashing — that's the service layer's responsibility.
     *
     * @param user User entity to save (with hashed password)
     * @return saved User entity with generated ID populated
     */
    public User save(User user) {
        String sql = "INSERT INTO users (email, password, role, created_at) VALUES (?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        Instant createdAt = user.getCreatedAt() != null ? user.getCreatedAt() : Instant.now();
        String role = user.getRole() != null ? user.getRole() : "ROLE_USER";

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] { "id" });
            ps.setString(1, user.getEmail());
            ps.setString(2, user.getPassword());
            ps.setString(3, role);
            ps.setTimestamp(4, Timestamp.from(createdAt));
            return ps;
        }, keyHolder);

        Long generatedId = extractGeneratedId(keyHolder);
        if (generatedId != null) {
            user.setId(generatedId);
        }
        user.setCreatedAt(createdAt);
        user.setRole(role);

        return user;
    }

    /**
     * Finds a user by their email address.
     * Used during login to retrieve the stored BCrypt hash for password comparison.
     *
     * @param email email to search for
     * @return Optional containing the User if found, or empty Optional
     */
    public Optional<User> findByEmail(String email) {
        String sql = "SELECT id, email, password, role, created_at FROM users WHERE email = ?";
        return jdbcTemplate.query(sql, USER_ROW_MAPPER, email).stream().findFirst();
    }

    /**
     * Finds a user by their primary key ID.
     * Can be used as a fallback during JWT validation if additional user data is needed.
     *
     * @param id user's primary key
     * @return Optional containing the User if found, or empty Optional
     */
    public Optional<User> findById(Long id) {
        String sql = "SELECT id, email, password, role, created_at FROM users WHERE id = ?";
        return jdbcTemplate.query(sql, USER_ROW_MAPPER, id).stream().findFirst();
    }

    /**
     * Checks whether an email is already registered.
     * Used during registration to prevent duplicate accounts.
     *
     * @param email email to check
     * @return true if email exists, false otherwise
     */
    public boolean existsByEmail(String email) {
        String sql = "SELECT COUNT(1) FROM users WHERE email = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, email);
        return count != null && count > 0;
    }

    /**
     * Extracts the auto-generated primary key from a KeyHolder after an INSERT.
     * Handles multiple key formats returned by different database drivers.
     */
    private Long extractGeneratedId(KeyHolder keyHolder) {
        if (keyHolder.getKeys() != null && !keyHolder.getKeys().isEmpty()) {
            Object idObj = keyHolder.getKeys().get("id");
            if (idObj == null) {
                idObj = keyHolder.getKeys().get("ID");
            }
            if (idObj instanceof Number number) {
                return number.longValue();
            }
            for (Object val : keyHolder.getKeys().values()) {
                if (val instanceof Number number) {
                    return number.longValue();
                }
            }
        }
        if (keyHolder.getKey() != null) {
            return keyHolder.getKey().longValue();
        }
        return null;
    }
}
