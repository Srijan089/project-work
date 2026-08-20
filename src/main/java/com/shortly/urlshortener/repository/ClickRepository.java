package com.shortly.urlshortener.repository;

import com.shortly.urlshortener.dto.UrlStatsResponse;
import com.shortly.urlshortener.model.Click;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/**
 * Data access repository for Click domain entities and analytics aggregations using Spring JDBC.
 */
@Repository
public class ClickRepository {

    private final JdbcTemplate jdbcTemplate;

    public ClickRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final RowMapper<Click> CLICK_ROW_MAPPER = (rs, rowNum) -> {
        Click click = new Click();
        click.setId(rs.getLong("id"));
        click.setUrlId(rs.getLong("url_id"));

        Timestamp clickedAtTs = rs.getTimestamp("clicked_at");
        if (clickedAtTs != null) {
            click.setClickedAt(clickedAtTs.toInstant());
        }

        click.setReferrer(rs.getString("referrer"));
        click.setUserAgent(rs.getString("user_agent"));
        click.setIpAddress(rs.getString("ip_address"));
        return click;
    };

    /**
     * Saves a new Click event record into the database and returns the saved entity with generated ID.
     *
     * @param click Click entity to persist
     * @return persisted Click entity with ID set
     */
    public Click save(Click click) {
        String sql = "INSERT INTO clicks (url_id, clicked_at, referrer, user_agent, ip_address) VALUES (?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        Instant clickedAt = click.getClickedAt() != null ? click.getClickedAt() : Instant.now();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] { "id" });
            ps.setLong(1, click.getUrlId());
            ps.setTimestamp(2, Timestamp.from(clickedAt));
            ps.setString(3, click.getReferrer());
            ps.setString(4, click.getUserAgent());
            ps.setString(5, click.getIpAddress());
            return ps;
        }, keyHolder);

        Long generatedId = extractGeneratedId(keyHolder);
        if (generatedId != null) {
            click.setId(generatedId);
        }
        click.setClickedAt(clickedAt);

        return click;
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
     * Calculates total clicks logged for a specific URL ID.
     *
     * @param urlId target URL ID
     * @return total click count
     */
    public long countByUrlId(Long urlId) {
        String sql = "SELECT COUNT(1) FROM clicks WHERE url_id = ?";
        Long count = jdbcTemplate.queryForObject(sql, Long.class, urlId);
        return count != null ? count : 0L;
    }

    /**
     * Retrieves daily click volume breakdown for a specific URL ID, grouped by calendar date.
     *
     * @param urlId target URL ID
     * @return list of daily click counts sorted by date descending
     */
    public List<UrlStatsResponse.DailyClickStat> getClicksByDate(Long urlId) {
        String sql = "SELECT CAST(clicked_at AS DATE) AS click_date, COUNT(*) AS count " +
                     "FROM clicks WHERE url_id = ? " +
                     "GROUP BY CAST(clicked_at AS DATE) " +
                     "ORDER BY click_date DESC";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Date date = rs.getDate("click_date");
            long count = rs.getLong("count");
            return new UrlStatsResponse.DailyClickStat(date != null ? date.toLocalDate() : null, count);
        }, urlId);
    }

    /**
     * Retrieves top HTTP referrers for a specific URL ID, defaulting empty/null referrers to 'Direct / None'.
     *
     * @param urlId target URL ID
     * @param limit maximum number of top referrers to return
     * @return list of referrer statistics sorted by click count descending
     */
    public List<UrlStatsResponse.ReferrerStat> getTopReferrers(Long urlId, int limit) {
        String sql = "SELECT COALESCE(NULLIF(TRIM(referrer), ''), 'Direct / None') AS ref_source, COUNT(*) AS count " +
                     "FROM clicks WHERE url_id = ? " +
                     "GROUP BY ref_source " +
                     "ORDER BY count DESC, ref_source ASC LIMIT ?";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            String refSource = rs.getString("ref_source");
            long count = rs.getLong("count");
            return new UrlStatsResponse.ReferrerStat(refSource, count);
        }, urlId, limit);
    }
}
