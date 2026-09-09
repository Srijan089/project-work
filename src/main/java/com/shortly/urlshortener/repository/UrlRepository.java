package com.shortly.urlshortener.repository;

import com.shortly.urlshortener.model.Url;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

/**
 * Data access repository for Url entities using Spring JDBC.
 */
@Repository
public class UrlRepository {

    private final JdbcTemplate jdbcTemplate;

    public UrlRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final RowMapper<Url> URL_ROW_MAPPER = (rs, rowNum) -> {
        Url url = new Url();
        url.setId(rs.getLong("id"));
        url.setLongUrl(rs.getString("long_url"));
        url.setShortCode(rs.getString("short_code"));

        Timestamp createdAtTs = rs.getTimestamp("created_at");
        if (createdAtTs != null) {
            url.setCreatedAt(createdAtTs.toInstant());
        }

        Timestamp expiresAtTs = rs.getTimestamp("expires_at");
        if (expiresAtTs != null) {
            url.setExpiresAt(expiresAtTs.toInstant());
        }

        return url;
    };

    /**
     * Saves a new Url record into the database and sets the generated primary key ID.
     *
     * @param url Url entity to save
     * @return saved Url entity with ID populated
     */
    public Url save(Url url) {
        String sql = "INSERT INTO urls (long_url, short_code, created_at, expires_at) VALUES (?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        Instant createdAt = url.getCreatedAt() != null ? url.getCreatedAt() : Instant.now();
        String initialShortCode = url.getShortCode() != null
                ? url.getShortCode()
                : "TMP" + (System.currentTimeMillis() % 10000000L);

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] { "id" });
            ps.setString(1, url.getLongUrl());
            ps.setString(2, initialShortCode);
            ps.setTimestamp(3, Timestamp.from(createdAt));
            ps.setTimestamp(4, url.getExpiresAt() != null ? Timestamp.from(url.getExpiresAt()) : null);
            return ps;
        }, keyHolder);

        Long generatedId = extractGeneratedId(keyHolder);
        if (generatedId != null) {
            url.setId(generatedId);
        }
        url.setCreatedAt(createdAt);

        return url;
    }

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

    /**
     * Finds a Url record by its unique Base62 short code.
     *
     * @param shortCode short URL identifier
     * @return Optional containing the Url if found, or empty Optional
     */
    public Optional<Url> findByShortCode(String shortCode) {
        String sql = "SELECT id, long_url, short_code, created_at, expires_at FROM urls WHERE short_code = ?";
        return jdbcTemplate.query(sql, URL_ROW_MAPPER, shortCode).stream().findFirst();
    }

    /**
     * Finds a Url record by its primary key ID.
     *
     * @param id surrogate primary key
     * @return Optional containing the Url if found, or empty Optional
     */
    public Optional<Url> findById(Long id) {
        String sql = "SELECT id, long_url, short_code, created_at, expires_at FROM urls WHERE id = ?";
        return jdbcTemplate.query(sql, URL_ROW_MAPPER, id).stream().findFirst();
    }

    /**
     * Updates the short code for an existing Url record by ID.
     *
     * @param id target URL ID
     * @param shortCode new short code
     * @return number of affected rows
     */
    public int updateShortCode(Long id, String shortCode) {
        String sql = "UPDATE urls SET short_code = ? WHERE id = ?";
        return jdbcTemplate.update(sql, shortCode, id);
    }

    /**
     * Checks whether a short code already exists in the database.
     *
     * @param shortCode short code to check
     * @return true if short code exists, false otherwise
     */
    public boolean existsByShortCode(String shortCode) {
        String sql = "SELECT COUNT(1) FROM urls WHERE short_code = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, shortCode);
        return count != null && count > 0;
    }

    /**
     * Deletes a Url record by its short code.
     *
     * @param shortCode short code of the URL to delete
     * @return true if deleted successfully, false otherwise
     */
    public boolean deleteByShortCode(String shortCode) {
        String sql = "DELETE FROM urls WHERE short_code = ?";
        return jdbcTemplate.update(sql, shortCode) > 0;
    }
}
