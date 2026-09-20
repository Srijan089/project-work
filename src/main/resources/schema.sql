-- ==============================================================================
-- 🗄️ DATABASE SCHEMA DEFINITION — PostgreSQL (Neon)
-- ==============================================================================
-- Project: Shortly — URL Shortener API with Analytics
-- Purpose:
--   1. Store URL mappings (original long URL <-> generated short code)
--   2. Record click events for real-time analytics
--
-- Why PostgreSQL?
--   - ACID compliance guarantees transactional integrity.
--   - High-speed B-tree indexing provides O(log N) lookup times.
--   - Rich SQL aggregation capabilities (GROUP BY, DATE_TRUNC, COUNT).
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 1. USERS TABLE: Authentication & User Accounts
-- ------------------------------------------------------------------------------
-- Stores registered user credentials and roles.
--
-- Real-Life Analogy:
-- Like the guest registry at a hotel front desk. Every guest (user) checks in
-- with their name (email) and a room key is issued (JWT). The password stored
-- here is never the actual password — it's a BCrypt hash (like storing a
-- fingerprint scan instead of the actual finger).

CREATE TABLE IF NOT EXISTS users (
    -- Surrogate Primary Key: Auto-incrementing 64-bit integer.
    id BIGSERIAL PRIMARY KEY,

    -- User's email address — serves as the login username.
    -- UNIQUE constraint prevents duplicate registrations.
    email VARCHAR(255) NOT NULL UNIQUE,

    -- BCrypt-hashed password (never stored as plain text).
    -- BCrypt hashes are always 60 characters: "$2a$12$..." format.
    -- VARCHAR(255) gives headroom for future algorithm upgrades.
    password VARCHAR(255) NOT NULL,

    -- Authorization role: 'ROLE_USER' or 'ROLE_ADMIN'.
    -- Spring Security expects roles prefixed with "ROLE_".
    role VARCHAR(50) NOT NULL DEFAULT 'ROLE_USER',

    -- Timestamp when the account was registered.
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);


-- ------------------------------------------------------------------------------
-- 2. URLS TABLE: Core URL Mapping Storage
-- ------------------------------------------------------------------------------
-- Stores the relationship between the original URL and the shortened code.
--
-- Real-Life Analogy:
-- Like a coat check ticket at a theater. The customer hands over their bulky coat
-- (long URL), gets a small brass token with number '7xK9' (short code). Whenever
-- they present the token, the attendant fetches their exact coat.

CREATE TABLE IF NOT EXISTS urls (
    -- Surrogate Primary Key: Auto-incrementing 64-bit integer.
    -- BIGSERIAL supports up to 9 quintillion records (future-proof scale).
    id BIGSERIAL PRIMARY KEY,

    -- The destination URL submitted by the client.
    -- Using TEXT instead of VARCHAR(255) because URLs can legitimately exceed 2,000 chars.
    long_url TEXT NOT NULL,

    -- The unique Base62 short identifier (e.g., 'aB3dE1').
    -- Length is capped at 10 characters (Base62 with 7 chars yields 3.5 trillion URLs).
    -- UNIQUE constraint automatically creates a B-Tree Index for O(log N) redirects.
    short_code VARCHAR(10) NOT NULL UNIQUE,

    -- Timestamp when the short link was generated.
    -- TIMESTAMP WITH TIME ZONE (TIMESTAMPTZ) avoids timezone mismatch bugs across servers.
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,

    -- Optional link expiration time.
    -- Allows support for self-expiring temporary links.
    expires_at TIMESTAMP WITH TIME ZONE
);

-- Add user ownership column to urls (nullable for backward compatibility with existing anonymous links).
-- ON DELETE SET NULL means if a user account is deleted, their links become anonymous
-- rather than being deleted — preserving existing short URLs and analytics.
ALTER TABLE urls ADD COLUMN IF NOT EXISTS user_id BIGINT REFERENCES users(id) ON DELETE SET NULL;

-- Index for fast lookup of all URLs owned by a specific user (e.g., "My Links" dashboard).
CREATE INDEX IF NOT EXISTS idx_urls_user_id ON urls(user_id);

-- Index for expiration cleanup / active link filtering:
-- Speeds up queries like: SELECT * FROM urls WHERE expires_at > NOW();
CREATE INDEX IF NOT EXISTS idx_urls_expires_at ON urls(expires_at);



-- ------------------------------------------------------------------------------
-- 3. CLICKS TABLE: Event Logging for Analytics
-- ------------------------------------------------------------------------------
-- Every time a user visits a shortened URL (GET /:shortCode), a record is inserted here.
--
-- Real-Life Analogy:
-- Like a turnstile counter at a metro station. Every person who walks through
-- increments the count, logs the time stamped on their transit card, and records
-- which station entrance they entered from (referrer).

CREATE TABLE IF NOT EXISTS clicks (
    -- Unique ID for each individual click event.
    id BIGSERIAL PRIMARY KEY,

    -- Foreign Key referencing the parent URL record.
    -- ON DELETE CASCADE ensures if a URL is deleted, all its click logs are cleaned up automatically.
    url_id BIGINT NOT NULL REFERENCES urls(id) ON DELETE CASCADE,

    -- Exact timestamp when the redirect was triggered.
    clicked_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,

    -- HTTP Referer header (where the user came from, e.g., 'https://twitter.com', 'https://linkedin.com').
    -- Nullable because direct browser address bar entries have no referrer.
    referrer VARCHAR(255),

    -- Browser / OS / Device details extracted from 'User-Agent' header.
    user_agent TEXT,

    -- Client IP address (Supports IPv4 '192.168.1.1' and IPv6 '2001:db8::1').
    ip_address VARCHAR(45)
);

-- ------------------------------------------------------------------------------
-- 4. ANALYTICS PERFORMANCE INDEXES
-- ------------------------------------------------------------------------------
-- WHY THESE INDEXES ARE ESSENTIAL IN PRODUCTION & INTERVIEWS:

-- Index 1: Foreign Key Index (url_id)
-- PostgreSQL does NOT automatically index foreign keys!
-- Without this index, calculating total clicks for a URL (COUNT(*) WHERE url_id = ?)
-- would require a FULL TABLE SCAN across millions of click records.
CREATE INDEX IF NOT EXISTS idx_clicks_url_id ON clicks(url_id);

-- Index 2: Composite Index (url_id, clicked_at)
-- Speeds up date-range aggregation queries for our analytics endpoint:
-- Example Query:
--   SELECT DATE_TRUNC('day', clicked_at) AS click_date, COUNT(*) AS count
--   FROM clicks
--   WHERE url_id = ?
--   GROUP BY click_date
--   ORDER BY click_date DESC;
-- This composite index satisfies both the filter (url_id) and group/sort (clicked_at)
-- directly in memory without scanning extra table pages.
CREATE INDEX IF NOT EXISTS idx_clicks_url_id_clicked_at ON clicks(url_id, clicked_at);
